package emk.bedrock.api.repository;

import emk.bedrock.api.exceptions.CustomException;
import emk.bedrock.api.exceptions.ExceptionCode;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBufferedFile;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;

public class FileRepository {

    private final static Logger LOGGER = LoggerFactory.getLogger(FileRepository.class);

    public static byte[] getBytesFromFile(String file) {
        String filePath = getPath() + "/" + file;
        Path path = Paths.get(filePath);
        byte[] data = null;
        try {
            data = Files.readAllBytes(path);
        } catch (IOException e) {
            throw new CustomException("Cannot read file content: " + filePath + ". Exception: " + e,
                    ExceptionCode.FILE_REPOSITORY);
        }
        return data;
    }

    public static String getStringFromFile(String file) {
        String filePath = getPath() + "/" + file;
        Path path = Paths.get(filePath);
        String dataStr = null;
        try {
            dataStr = Files.readString(path);
        } catch (IOException e) {
            throw new CustomException("Cannot read file content: " + filePath + ". Exception: " + e,
                    ExceptionCode.FILE_REPOSITORY);
        }
        return dataStr;
    }

    public static void writeDataToFile(String file, String data) {
        String filePath = getPath() + "/" + file;
        Path path = Paths.get(filePath);
        byte[] strToBytes = data.getBytes();
        try {
            Files.write(path, strToBytes);
        } catch (IOException e) {
            throw new CustomException("Cannot write body to file: " + filePath + ". Exception: " + e,
                    ExceptionCode.FILE_REPOSITORY);
        }
    }

    private static Path getPath() {
        Path path = null;
        try {
            path = Paths.get(Objects.requireNonNull(FileRepository.class.getResource("/")).toURI());
        } catch (URISyntaxException e) {
            throw new CustomException("Cannot get resource path. Exception: " + e,
                    ExceptionCode.FILE_REPOSITORY);
        }
        return path;
    }

    public static String readPdf(String filePath)  {
        PDDocument document = null;
        String pdfStr = null;
        try {
            document = Loader.loadPDF(new RandomAccessReadBufferedFile(filePath));
        } catch (IOException e) {
            LOGGER.error("ERROR: readPdf exception: Loader.loadPDF");
            throw new CustomException(e.getMessage(), ExceptionCode.PDF);
        }
        if (document.isEncrypted()) {
            throw new CustomException("Document is encrypted", ExceptionCode.PDF);
        }
        PDFTextStripper pdfStripper = new PDFTextStripper();
        try {
            pdfStr =  pdfStripper.getText(document);
        } catch (IOException e) {
            LOGGER.error("ERROR: readPdf exception: pdfStripper.getText");
            throw new CustomException(e.getMessage(), ExceptionCode.PDF);
        }
        return pdfStr;
    }

}
