package in.pishon.shop.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Stores uploaded images on local disk. On the Oracle VM this directory sits
 * outside the jar so redeploying the app never wipes the product photographs.
 */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);
    private static final Set<String> ALLOWED = Set.of("png", "jpg", "jpeg", "webp", "svg");
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private final Path root;

    public FileStorageService(@Value("${pishon.upload-dir:uploads}") String uploadDir) throws IOException {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(this.root);
        log.info("Uploads directory: {}", this.root);
    }

    public Path root() {
        return root;
    }

    /** Returns the public path, e.g. /uploads/logo-3f9c.png */
    public String store(MultipartFile file, String prefix) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("No file was uploaded");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("That file is larger than 5 MB");
        }

        String ext = extensionOf(file.getOriginalFilename());
        if (!ALLOWED.contains(ext)) {
            throw new IllegalArgumentException(
                    "Only PNG, JPG, WEBP or SVG images are accepted (got ." + ext + ")");
        }

        // Generated name: the original filename is never trusted as a path.
        String name = prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
        Path target = root.resolve(name).normalize();

        if (!target.startsWith(root)) {
            throw new IllegalArgumentException("Invalid file name");
        }

        try (var in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save the uploaded file", e);
        }

        log.info("Stored upload {}", name);
        return "/uploads/" + name;
    }

    private static String extensionOf(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
