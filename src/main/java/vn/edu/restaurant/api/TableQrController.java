package vn.edu.restaurant.api;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

@RestController
@RequestMapping("/api/tables")
public class TableQrController {
    private final String publicUrl;
    public TableQrController(@Value("${app.public-url}") String publicUrl) { this.publicUrl = publicUrl; }

    @GetMapping(value = "/{tableNumber}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qr(@PathVariable int tableNumber) throws WriterException, IOException {
        if (tableNumber < 1 || tableNumber > 200) throw new IllegalArgumentException("Số bàn phải từ 1 đến 200.");
        String baseUrl = publicUrl == null || publicUrl.isBlank()
                ? ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString()
                : publicUrl.replaceAll("/+$", "");
        String target = baseUrl + "/?table=" + tableNumber;
        var matrix = new QRCodeWriter().encode(target, BarcodeFormat.QR_CODE, 360, 360);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(matrix, "PNG", output);
        return ResponseEntity.ok().cacheControl(CacheControl.noCache()).contentType(MediaType.IMAGE_PNG).body(output.toByteArray());
    }
}
