package com.fileku;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import com.android.apksig.ApkSigner;
import com.android.tools.r8.D8;
import com.android.tools.r8.D8Command;
import com.android.tools.r8.OutputMode;
import java.io.*;
import java.nio.file.Path;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.zip.*;
import org.eclipse.jdt.internal.compiler.batch.Main;

/** aapt2 -> ECJ -> D8 -> gabung -> tanda tangan. */
final class Builder {
    static String build(Context c, File project, String name) throws Exception {
        File aapt2 = new File(c.getApplicationInfo().nativeLibraryDir, "libaapt2.so");
        if (!aapt2.exists()) throw new IOException("aapt2 tidak ada di APK ini (butuh HP arm64)");
        File jar = new File(c.getFilesDir(), "android.jar");
        File part = new File(c.getFilesDir(), "android.jar.tmp");
        if (!jar.exists()) {
            try (InputStream in = c.getAssets().open("android.jar"); OutputStream out = new FileOutputStream(part)) {
                Fs.copy(in, out);
            }
            if (!part.renameTo(jar)) throw new IOException("Gagal menyiapkan android.jar");
        }
        File work = new File(c.getCacheDir(), "build");
        delete(work);
        File gen = new File(work, "gen"), classes = new File(work, "classes"), dex = new File(work, "dex");
        gen.mkdirs(); classes.mkdirs(); dex.mkdirs();
        File compiled = new File(work, "res.zip"), base = new File(work, "base.apk");

        exec(aapt2.getPath(), "compile", "--dir", new File(project, "res").getPath(), "-o", compiled.getPath());
        exec(aapt2.getPath(), "link", "-o", base.getPath(), "-I", jar.getPath(),
                "--manifest", new File(project, "AndroidManifest.xml").getPath(), "--java", gen.getPath(),
                "--min-sdk-version", "21", "--target-sdk-version", "34",
                "--version-code", "1", "--version-name", "1.0", "--auto-add-overlay", compiled.getPath());

        StringWriter log = new StringWriter();
        PrintWriter writer = new PrintWriter(log);
        boolean ok = new Main(writer, writer, false, null, null).compile(new String[]{"-1.7", "-nowarn", "-proc:none", "-encoding", "UTF-8",
                "-bootclasspath", jar.getPath(), "-d", classes.getPath(),
                new File(project, "java").getPath(), gen.getPath()});
        writer.flush();
        if (!ok) throw new IOException("Error Java:\n" + log);

        List<Path> inputs = new ArrayList<>();
        collect(classes, inputs);
        D8.run(D8Command.builder().addProgramFiles(inputs).addLibraryFiles(jar.toPath())
                .setMinApiLevel(21).setOutput(dex.toPath(), OutputMode.DexIndexed).build());

        File unsigned = new File(work, "unsigned.apk");
        merge(base, dex, unsigned);
        File out = new File(project, name + ".apk");
        sign(unsigned, out);
        return out.getPath();
    }

    private static void exec(String... argv) throws Exception {
        Process p = new ProcessBuilder(argv).redirectErrorStream(true).start();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Fs.copy(p.getInputStream(), out);
        if (p.waitFor() != 0) throw new IOException("Error aapt2 (" + argv[1] + "):\n" + out);
    }

    private static void collect(File dir, List<Path> out) {
        for (File f : dir.listFiles()) {
            if (f.isDirectory()) collect(f, out);
            else if (f.getName().endsWith(".class")) out.add(f.toPath());
        }
    }

    static void delete(File f) {
        File[] children = f.listFiles();
        if (children != null) for (File c : children) delete(c);
        f.delete();
    }

    private static void merge(File base, File dex, File out) throws IOException {
        try (ZipFile in = new ZipFile(base); ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(out))) {
            // resources.arsc harus pertama dan tanpa kompresi agar sejajar 4 byte
            ZipEntry arsc = in.getEntry("resources.arsc");
            if (arsc != null) {
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                try (InputStream s = in.getInputStream(arsc)) { Fs.copy(s, data); }
                CRC32 crc = new CRC32();
                crc.update(data.toByteArray());
                ZipEntry e = new ZipEntry("resources.arsc");
                e.setMethod(ZipEntry.STORED);
                e.setSize(data.size());
                e.setCrc(crc.getValue());
                zip.putNextEntry(e);
                data.writeTo(zip);
                zip.closeEntry();
            }
            for (ZipEntry e : Collections.list(in.entries())) {
                if (e.getName().equals("resources.arsc")) continue;
                zip.putNextEntry(new ZipEntry(e.getName()));
                try (InputStream s = in.getInputStream(e)) { Fs.copy(s, zip); }
                zip.closeEntry();
            }
            for (File f : dex.listFiles()) {
                zip.putNextEntry(new ZipEntry(f.getName()));
                try (InputStream s = new FileInputStream(f)) { Fs.copy(s, zip); }
                zip.closeEntry();
            }
        }
    }

    private static void sign(File in, File out) throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (!store.containsAlias("fileku")) {
            KeyPairGenerator g = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, "AndroidKeyStore");
            g.initialize(new KeyGenParameterSpec.Builder("fileku", KeyProperties.PURPOSE_SIGN)
                    .setKeySize(2048)
                    .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA512)
                    .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
                    .build());
            g.generateKeyPair();
        }
        ApkSigner.SignerConfig signer = new ApkSigner.SignerConfig.Builder("fileku",
                (PrivateKey) store.getKey("fileku", null),
                Collections.singletonList((X509Certificate) store.getCertificate("fileku"))).build();
        new ApkSigner.Builder(Collections.singletonList(signer))
                .setInputApk(in).setOutputApk(out).setMinSdkVersion(21)
                .setV1SigningEnabled(true).setV2SigningEnabled(true)
                .build().sign();
    }
}
