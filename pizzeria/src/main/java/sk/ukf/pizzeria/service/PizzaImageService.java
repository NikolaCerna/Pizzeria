package sk.ukf.pizzeria.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

@Service
public class PizzaImageService {

    private static final Logger log =
            LoggerFactory.getLogger(PizzaImageService.class);

    private static final long MAX_SIZE = 5 * 1024 * 1024;
    private static final long MAX_PIXELS = 12_000_000;
    private static final int MAX_DIMENSION = 1600;

    private static final Set<String> ALLOWED_FORMATS =
            Set.of("jpeg", "jpg", "png", "webp");

    private final Path directory;

    public PizzaImageService(
            @Value("${app.upload.dir}") String uploadDir
    ) throws IOException {

        directory = Path.of(uploadDir)
                .toAbsolutePath()
                .normalize();

        Files.createDirectories(directory);
    }

    public Path getDirectory() {
        return directory;
    }

    public String store(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Vyberte obrázok."
            );
        }

        if (file.getSize() > MAX_SIZE) {
            throw new IllegalArgumentException(
                    "Obrázok môže mať najviac 5 MB."
            );
        }

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException(
                    "Ukladanie obrázka vyžaduje transakciu."
            );
        }

        BufferedImage image = resize(readImage(file));

        Path target = null;

        try {

            target = Files.createTempFile(
                    directory, "pizza-", ".jpg"
            );

            if (!ImageIO.write(image, "jpg", target.toFile())) {
                throw new IOException(
                        "Obrázok sa nepodarilo spracovať."
                );
            }

        } catch (IOException | RuntimeException ex) {

            deleteFile(target);

            throw new IllegalArgumentException(
                    "Obrázok sa nepodarilo uložiť.", ex
            );
        }

        Path savedFile = target;

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        if (status == STATUS_ROLLED_BACK) {
                            deleteFile(savedFile);
                        }
                    }
                }
        );

        return "/uploads/pizzas/" + savedFile.getFileName();
    }

    private BufferedImage readImage(MultipartFile file) {

        try (
                var input = file.getInputStream();
                var stream = new MemoryCacheImageInputStream(input)
        ) {

            var readers = ImageIO.getImageReaders(stream);

            if (!readers.hasNext()) {
                throw new IllegalArgumentException(
                        "Súbor nie je platný obrázok."
                );
            }

            ImageReader reader = readers.next();

            try {

                String format = reader.getFormatName()
                        .toLowerCase(Locale.ROOT);

                if (!ALLOWED_FORMATS.contains(format)) {
                    throw new IllegalArgumentException(
                            "Povolené formáty sú JPG, PNG a WebP."
                    );
                }

                reader.setInput(stream, false, true);

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width <= 0 || height <= 0
                        || width > 6000 || height > 6000
                        || (long) width * height > MAX_PIXELS) {

                    throw new IllegalArgumentException(
                            "Obrázok má príliš veľké rozmery."
                    );
                }

                BufferedImage image = reader.read(0);

                if (image == null) {
                    throw new IllegalArgumentException(
                            "Obrázok sa nepodarilo načítať."
                    );
                }

                return image;

            } finally {
                reader.dispose();
            }

        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {

            throw new IllegalArgumentException(
                    "Obrázok je poškodený alebo neplatný.", ex
            );
        }
    }

    private BufferedImage resize(BufferedImage source) {

        double scale = Math.min(
                1.0,
                (double) MAX_DIMENSION /
                        Math.max(source.getWidth(), source.getHeight())
        );

        int width = Math.max(
                1, (int) Math.round(source.getWidth() * scale)
        );

        int height = Math.max(
                1, (int) Math.round(source.getHeight() * scale)
        );

        BufferedImage result = new BufferedImage(
                width, height, BufferedImage.TYPE_INT_RGB
        );

        Graphics2D graphics = result.createGraphics();

        try {

            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);

            graphics.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC
            );

            graphics.drawImage(
                    source, 0, 0, width, height, null
            );

        } finally {
            graphics.dispose();
        }

        return result;
    }

    private void deleteFile(Path path) {

        if (path == null) {
            return;
        }

        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("Nepodarilo sa odstrániť obrázok {}", path, ex);
        }
    }
}