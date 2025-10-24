package com.android.launcher3.theme;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;

// 严格的行读取器
class StrictLineReader implements Closeable {
    private final InputStream in;
    private final Charset charset;
    private byte[] buf;
    private int pos;
    private int end;

    public StrictLineReader(InputStream in, Charset charset) {
        this(in, 8192, charset);
    }

    public StrictLineReader(InputStream in, int capacity, Charset charset) {
        if (in == null || charset == null) {
            throw new NullPointerException();
        }
        if (capacity < 0) {
            throw new IllegalArgumentException("capacity <= 0");
        }
        if (!charset.equals(Util.US_ASCII)) {
            throw new IllegalArgumentException("Unsupported encoding");
        }

        this.in = in;
        this.charset = charset;
        buf = new byte[capacity];
    }

    public String readLine() throws IOException {
        synchronized (in) {
            if (buf == null) {
                throw new IOException("LineReader is closed");
            }

            // 读取更多数据如果缓冲区已空
            if (pos >= end) {
                fillBuf();
            }
            // 尝试在缓冲区中查找行结束符
            for (int i = pos; i < end; i++) {
                if (buf[i] == '\n') {
                    int lineEnd = (i > pos && buf[i - 1] == '\r') ? i - 1 : i;
                    String res = new String(buf, pos, lineEnd - pos, charset.name());
                    pos = i + 1;
                    return res;
                }
            }

            // 没有找到行结束符，分配新缓冲区
            ByteArrayOutputStream out = new ByteArrayOutputStream(80) {
                @Override
                public String toString() {
                    int length = (count > 0 && buf[count - 1] == '\r') ? count - 1 : count;
                    return new String(buf, 0, length, charset);
                }
            };

            while (true) {
                out.write(buf, pos, end - pos);
                // 标记缓冲区消耗
                end = -1;
                fillBuf();
                // 尝试在缓冲区中查找行结束符
                for (int i = pos; i < end; i++) {
                    if (buf[i] == '\n') {
                        if (i != pos) {
                            out.write(buf, pos, i - pos);
                        }
                        pos = i + 1;
                        return out.toString();
                    }
                }
            }
        }
    }

    private void fillBuf() throws IOException {
        int result = in.read(buf, 0, buf.length);
        if (result == -1) {
            throw new EOFException();
        }
        pos = 0;
        end = result;
    }

    @Override
    public void close() throws IOException {
        synchronized (in) {
            if (buf != null) {
                buf = null;
                in.close();
            }
        }
    }
}