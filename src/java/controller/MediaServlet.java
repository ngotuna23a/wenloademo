package controller;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Iterator;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import model.Account;
import util.Access;
import util.Web;

@WebServlet({"/admin/upload", "/media"})
@MultipartConfig(maxFileSize = MediaServlet.MAX_BYTES, maxRequestSize = MediaServlet.MAX_BYTES + 32768)
public final class MediaServlet extends HttpServlet {
    static final int MAX_BYTES = 5 * 1024 * 1024;

    static Path directory() {
        String configured = System.getenv("SHOP_UPLOAD_DIR");
        return configured == null || configured.isBlank()
                ? Path.of(System.getProperty("catalina.base"), "shop-uploads") : Path.of(configured);
    }

    static boolean exists(String name) {
        return Web.mediaName(name) && Files.isRegularFile(directory().resolve(name), LinkOption.NOFOLLOW_LINKS);
    }

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String name = req.getParameter("name");
        if (!"/media".equals(req.getServletPath()) || !exists(name)) { res.sendError(404); return; }
        Path file = directory().resolve(name);
        res.setHeader("X-Content-Type-Options", "nosniff");
        res.setHeader("Cache-Control", "public, max-age=31536000, immutable");
        res.setContentType(name.endsWith(".jpg") ? "image/jpeg" : name.endsWith(".png") ? "image/png" : "image/webp");
        res.setContentLengthLong(Files.size(file));
        Files.copy(file, res.getOutputStream());
    }

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        if (!"/admin/upload".equals(req.getServletPath())) { res.sendError(405); return; }
        Account actor = Access.current(req);
        if (actor == null || !actor.isAdmin()) { res.sendError(403); return; }
        res.setHeader("Cache-Control", "no-store");
        if (req.getContentType() == null || !req.getContentType().startsWith("multipart/form-data")) {
            res.sendError(415); return;
        }
        Part image;
        try {
            image = req.getPart("image");
            if (!Access.validCsrf(req)) { res.sendError(403); return; }
        } catch (IllegalStateException oversized) { res.sendError(413); return; }
        if (image == null || image.getSize() == 0) { res.sendError(400); return; }
        if (image.getSize() > MAX_BYTES) { res.sendError(413); return; }
        byte[] bytes;
        try (InputStream in = image.getInputStream()) { bytes = in.readNBytes(MAX_BYTES + 1); }
        if (bytes.length > MAX_BYTES) { res.sendError(413); return; }
        String suffix;
        try { suffix = format(bytes); }
        catch (IOException | IllegalArgumentException invalid) { res.sendError(415); return; }
        Path dir = Files.createDirectories(directory());
        String name = UUID.randomUUID() + "." + suffix;
        Files.write(dir.resolve(name), bytes, StandardOpenOption.CREATE_NEW);
        res.setStatus(201);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"path\":\"media?name=" + name + "\"}");
    }

    private static String format(byte[] bytes) throws IOException {
        if (bytes.length >= 20 && tag(bytes, 0).equals("RIFF") && tag(bytes, 8).equals("WEBP")) {
            validateWebP(bytes);
            return "webp";
        }
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IllegalArgumentException();
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName();
                if (!"JPEG".equalsIgnoreCase(format) && !"PNG".equalsIgnoreCase(format)) throw new IllegalArgumentException();
                reader.setInput(input, true, true);
                dimensions(reader.getWidth(0), reader.getHeight(0));
                BufferedImage decoded = reader.read(0);
                if (decoded == null) throw new IllegalArgumentException();
                decoded.flush();
                return format.equalsIgnoreCase("JPEG") ? "jpg" : "png";
            } finally { reader.dispose(); }
        }
    }

    // Java 17 includes no WebP reader. Check RIFF bounds, static VP8/VP8L headers and frame dimensions.
    private static void validateWebP(byte[] bytes) {
        ByteBuffer data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        if (data.getInt(4) != bytes.length - 8) throw new IllegalArgumentException();
        boolean frame = false;
        for (int pos = 12; pos < bytes.length;) {
            if (bytes.length - pos < 8) throw new IllegalArgumentException();
            String chunk = tag(bytes, pos);
            int size = data.getInt(pos + 4);
            int start = pos + 8;
            if (size < 0 || size + (long)(size & 1) > bytes.length - start) throw new IllegalArgumentException();
            if (chunk.equals("VP8 ")) {
                if (frame || size < 11 || (bytes[start] & 1) != 0 || bytes[start+3] != (byte)0x9d
                        || bytes[start+4] != 1 || bytes[start+5] != 0x2a) throw new IllegalArgumentException();
                dimensions(data.getShort(start+6) & 0x3fff, data.getShort(start+8) & 0x3fff);
                frame = true;
            } else if (chunk.equals("VP8L")) {
                if (frame || size < 6 || bytes[start] != 0x2f) throw new IllegalArgumentException();
                int bits = data.getInt(start+1);
                if ((bits >>> 29) != 0) throw new IllegalArgumentException();
                dimensions((bits & 0x3fff)+1, ((bits >>> 14) & 0x3fff)+1);
                frame = true;
            } else if (chunk.equals("ANIM") || chunk.equals("ANMF")) throw new IllegalArgumentException();
            pos = start + size + (size & 1);
        }
        if (!frame) throw new IllegalArgumentException();
    }

    private static String tag(byte[] bytes, int at) {
        return new String(bytes, at, 4, StandardCharsets.US_ASCII);
    }
    private static void dimensions(int width, int height) {
        if (width < 1 || height < 1 || width > 8192 || height > 8192 || (long)width * height > 16000000)
            throw new IllegalArgumentException();
    }
}
