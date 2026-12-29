package com.peach.fileservice.proxy;


import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * ClamAV 客户端。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
public class ClamAVClient {

    private String hostName;
    private int port;
    private int timeout;

    // 不要超过 clamd.conf 中定义的 StreamMaxLength，否则 clamd 会回复 "INSTREAM size limit exceeded" 并关闭连接。
    /**
     * 向病毒扫描服务发送的单块字节数。
     */
    private static final int CHUNK_SIZE = 2048;

    /**
     * 连接病毒扫描服务的默认超时。
     */
    private static final int DEFAULT_TIMEOUT = 500;

    /**
     * 探活响应中 PONG 的长度。
     */
    private static final int PONG_REPLY_LEN = 4;

    /**
     * @param hostName 运行 clamav-daemon 的服务器主机名
     * @param port clamav-daemon 监听的端口（默认可能不监听端口，请检查 clamav 配置）
     * @param timeout 超时时间，0 表示无限超时（不推荐，但会被接受）
     */
    public ClamAVClient(String hostName, int port, int timeout)  {
        if (timeout < 0) {
            throw new IllegalArgumentException("Negative timeout value does not make sense.");
        }
        this.hostName = hostName;
        this.port = port;
        this.timeout = timeout;
    }

    public ClamAVClient(String hostName, int port) {
        this(hostName, port, DEFAULT_TIMEOUT);
    }

    /**
     * 向 clamd 发送 PING 命令以测试其是否响应。
     *
     * @return 服务器返回正确的 ping 响应时为 true
     */
    public boolean ping() throws IOException {
        try (Socket s = new Socket(hostName,port); OutputStream outs = s.getOutputStream()) {
            s.setSoTimeout(timeout);
            outs.write(asBytes("zPING\0"));
            outs.flush();
            byte[] b = new byte[PONG_REPLY_LEN];
            InputStream inputStream = s.getInputStream();
            int copyIndex = 0;
            int readResult;
            do {
                readResult = inputStream.read(b, copyIndex, Math.max(b.length - copyIndex, 0));
                copyIndex += readResult;
            } while (readResult > 0);
            return Arrays.equals(b, asBytes("PONG"));
        }
    }

    /**
     * 分块将给定数据流式发送至服务端，整个数据不会全部保留在内存中。
     * 如果不希望数据保留在内存中（例如扫描磁盘上的文件），建议使用此方法。
     * 由于参数 InputStream 不会重置，扫描后该流将处于 EOF 状态，无法再次使用。
     * 如果希望扫描数据后继续使用该数据，请考虑使用 {@link #scan(byte[]) scan(byte[] in)}。
     * <p>
     * 打开一个 Socket 并读取响应。参数输入流不会被关闭。
     *
     * @param is 待扫描的数据，本方法不会关闭它
     * @return 服务端响应
     */
    public byte[] scan(InputStream is) throws IOException {
        try (Socket s = new Socket(hostName,port); OutputStream outs = new BufferedOutputStream(s.getOutputStream())) {
            s.setSoTimeout(timeout);

            // 握手
            outs.write(asBytes("zINSTREAM\0"));
            outs.flush();
            byte[] chunk = new byte[CHUNK_SIZE];

            try (InputStream clamIs = s.getInputStream()) {
                // 发送数据
                int read = is.read(chunk);
                while (read >= 0) {
                    // 分块格式为：'<length><data>'，其中 <length> 为后续数据字节数，
                    // 以 4 字节无符号整数（网络字节序）表示，<data> 为实际数据块。
                    // 发送长度为 0 的分块即表示流式传输结束。
                    byte[] chunkSize = ByteBuffer.allocate(4).putInt(read).array();

                    outs.write(chunkSize);
                    outs.write(chunk, 0, read);
                    if (clamIs.available() > 0) {
                        // 在扫描命令尚未结束前，服务端已返回响应
                        byte[] reply = assertSizeLimit(readAll(clamIs));
                        throw new IOException("Scan aborted. Reply from server: " + new String(reply, StandardCharsets.US_ASCII));
                    }
                    read = is.read(chunk);
                }

                // 结束扫描
                outs.write(new byte[]{0,0,0,0});
                outs.flush();
                // 读取响应
                return assertSizeLimit(readAll(clamIs));
            }
        }
    }

    /**
     * 将内存数据送交病毒扫描服务，通信失败时抛出 IOException。
     *
     * @param in 待扫描的字节
     * @return 扫描服务原始响应
     * @throws IOException 传输或读取响应失败
     */
    public byte[] scan(byte[] in) throws IOException {
        ByteArrayInputStream bis = new ByteArrayInputStream(in);
        return scan(bis);
    }

    /**
     * 检查扫描响应同时包含成功标记且没有病毒命中标记。
     *
     * @param reply 扫描服务原始响应
     * @return 响应包含 OK 且不含 FOUND 时为 true
     */
    public static boolean isCleanReply(byte[] reply) {
        String r = new String(reply, StandardCharsets.US_ASCII);
        return (r.contains("OK") && !r.contains("FOUND"));
    }


    /**
     * 拒绝超过扫描上限的内容。
     *
     * @param reply 服务端响应
     * @return 通过大小检查的内容
     * @throws IllegalStateException 扫描服务报告内容超过上限
     */
    private byte[] assertSizeLimit(byte[] reply) {
        String r = new String(reply, StandardCharsets.US_ASCII);
        if (r.startsWith("INSTREAM size limit exceeded.")) {
            throw new IllegalStateException("Clamd size limit exceeded. Full reply from server: " + r);
        }
        return reply;
    }

    // 基于 ASCII 字符集进行字节转换，不受当前系统区域设置影响
    private static byte[] asBytes(String s) {
        return s.getBytes(StandardCharsets.US_ASCII);
    }

    /**
     * 读完扫描服务返回的响应。
     *
     * @param is 输入流
     * @return 响应字节
     */
    private static byte[] readAll(InputStream is) throws IOException {
        ByteArrayOutputStream tmp = new ByteArrayOutputStream();

        byte[] buf = new byte[2000];
        int read = 0;
        do {
            read = is.read(buf);
            tmp.write(buf, 0, read);
        } while ((read > 0) && (is.available() > 0));
        return tmp.toByteArray();
    }

    /**
     * 读取扫描服务版本。
     *
     * @return 扫描服务版本
     */
    public String getVersion() throws IOException {
        try (Socket socket = new Socket(hostName, port);
             OutputStream out = socket.getOutputStream();
             InputStream in = socket.getInputStream()) {
            socket.setSoTimeout(timeout);
            out.write(asBytes("zVERSION\0"));
            out.flush();
            byte[] buffer = new byte[2048];
            int len = in.read(buffer);
            return new String(buffer, 0, len, StandardCharsets.US_ASCII).trim();
        }
    }

    /**
     * 读取扫描服务返回的运行统计。
     *
     * @return 扫描服务统计
     */
    public String getStats() throws IOException {
        try (Socket socket = new Socket(hostName, port);
             OutputStream out = socket.getOutputStream();
             InputStream in = socket.getInputStream()) {
            socket.setSoTimeout(timeout);
            out.write(asBytes("zSTATS\0"));
            out.flush();
            ByteArrayOutputStream tmp = new ByteArrayOutputStream();
            byte[] buf = new byte[2048];
            int len;
            while ((len = in.read(buf)) != -1) {
                tmp.write(buf, 0, len);
            }
            return new String(tmp.toByteArray(), StandardCharsets.US_ASCII);
        }
    }
}
