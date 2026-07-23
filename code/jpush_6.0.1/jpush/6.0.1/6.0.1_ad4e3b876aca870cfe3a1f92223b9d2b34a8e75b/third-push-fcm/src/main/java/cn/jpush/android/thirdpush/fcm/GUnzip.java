package cn.jpush.android.thirdpush.fcm;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.util.zip.GZIPInputStream;

public class GUnzip {
    public static byte[] gUnzip(byte[] src) throws IOException {
        if (src != null && src.length != 0) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ByteArrayInputStream in = new ByteArrayInputStream(src);
            GZIPInputStream gUnzip = null;

            try {
                gUnzip = new GZIPInputStream(in);
                byte[] buffer = new byte[256];

                int n;
                while((n = gUnzip.read(buffer)) >= 0) {
                    out.write(buffer, 0, n);
                }

                byte[] var6 = out.toByteArray();
                return var6;
            } finally {
                closeQuietly(out);
                closeQuietly(in);
                closeQuietly(gUnzip);
            }
        } else {
            return src;
        }
    }

    public static void closeQuietly(Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException var2) {
            }
        }

    }

}
