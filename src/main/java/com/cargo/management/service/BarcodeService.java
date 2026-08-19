package com.cargo.management.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Hashtable;

public class BarcodeService {
    private static final int DEFAULT_SIZE = 256;
    private static final int WIDTH = 200;
    private static final int HEIGHT = 80;

    /**
     * Generates a QR code image for the given tracking number.
     */
    public BufferedImage generateQrCode(String trackingNumber, int size) throws WriterException {
        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        Hashtable<EncodeHintType, Object> hints = new Hashtable<>();
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 1);

        BitMatrix bitMatrix = qrCodeWriter.encode(trackingNumber, BarcodeFormat.QR_CODE, size, size, hints);
        return MatrixToImageWriter.toBufferedImage(bitMatrix);
    }

    /**
     * Generates a QR code as an ImageIcon with the tracking number as a label below.
     */
    public ImageIcon generateQrCodeIcon(String trackingNumber) {
        return generateQrCodeIcon(trackingNumber, DEFAULT_SIZE);
    }

    public ImageIcon generateQrCodeIcon(String trackingNumber, int size) {
        try {
            BufferedImage qrImage = generateQrCode(trackingNumber, size);
            int labelHeight = 30;
            BufferedImage combined = new BufferedImage(size, size + labelHeight, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = combined.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, size, size + labelHeight);
            g.drawImage(qrImage, 0, 0, null);
            g.setColor(Color.BLACK);
            g.setFont(new Font("Monospaced", Font.BOLD, 14));
            int textWidth = g.getFontMetrics().stringWidth(trackingNumber);
            g.drawString(trackingNumber, (size - textWidth) / 2, size + 20);
            g.dispose();
            return new ImageIcon(combined);
        } catch (WriterException e) {
            throw new RuntimeException("Failed to generate QR code for: " + trackingNumber, e);
        }
    }

    /**
     * Saves a QR code image to a file. Returns the path to the saved file.
     */
    public Path saveQrCodeToFile(String trackingNumber, String outputDir) throws IOException {
        try {
            BufferedImage qrImage = generateQrCode(trackingNumber, WIDTH);
            Path directory = Paths.get(outputDir == null ? "barcodes" : outputDir);
            if (!Files.exists(directory)) {
                Files.createDirectories(directory);
            }
            String fileName = sanitizeFileName(trackingNumber) + ".png";
            Path outputPath = directory.resolve(fileName);
            ImageIO.write(qrImage, "PNG", outputPath.toFile());
            return outputPath;
        } catch (WriterException e) {
            throw new IOException("Failed to generate QR code", e);
        }
    }

    /**
     * Generates a simple barcode (Code128) as a BufferedImage.
     */
    public BufferedImage generateBarcode(String trackingNumber) throws WriterException {
        com.google.zxing.oned.Code128Writer writer = new com.google.zxing.oned.Code128Writer();
        Hashtable<EncodeHintType, Object> hints = new Hashtable<>();
        hints.put(EncodeHintType.MARGIN, 4);
        BitMatrix bitMatrix = writer.encode(trackingNumber, BarcodeFormat.CODE_128, WIDTH, HEIGHT, hints);
        return MatrixToImageWriter.toBufferedImage(bitMatrix);
    }

    /**
     * Generates a barcode as an ImageIcon with the tracking number as a label below.
     */
    public ImageIcon generateBarcodeIcon(String trackingNumber) {
        try {
            BufferedImage barcodeImage = generateBarcode(trackingNumber);
            int labelHeight = 30;
            BufferedImage combined = new BufferedImage(WIDTH, HEIGHT + labelHeight, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = combined.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, WIDTH, HEIGHT + labelHeight);
            g.drawImage(barcodeImage, 0, 0, null);
            g.setColor(Color.BLACK);
            g.setFont(new Font("Monospaced", Font.BOLD, 14));
            int textWidth = g.getFontMetrics().stringWidth(trackingNumber);
            g.drawString(trackingNumber, (WIDTH - textWidth) / 2, HEIGHT + 20);
            g.dispose();
            return new ImageIcon(combined);
        } catch (WriterException e) {
            throw new RuntimeException("Failed to generate barcode for: " + trackingNumber, e);
        }
    }

    private String sanitizeFileName(String name) {
        return name.replaceAll("[^a-zA-Z0-9-_]", "_");
    }
}