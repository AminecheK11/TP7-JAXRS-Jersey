package ma.emsi.banque;

import java.net.URI;
import java.net.http.*;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        useMainMethod = SpringBootTest.UseMainMethod.ALWAYS,
        properties = "spring.datasource.url=jdbc:h2:mem:banque_test")
class MsBanqueApplicationTests {
    @LocalServerPort int port;
    private final HttpClient client = HttpClient.newHttpClient();

    private String request(String method, String path, String format, String body, int status)
            throws Exception {
        var url = URI.create("http://127.0.0.1:" + port + "/banque/comptes" + path);
        var request = HttpRequest.newBuilder(url).header("Accept", format)
                .header("Content-Type", format)
                .method(method, HttpRequest.BodyPublishers.ofString(body)).build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), method + " " + path + " " + response.body());
        if (status == 200) {
            assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith(format));
        }
        return response.body();
    }

    @ParameterizedTest
    @ValueSource(strings = {"application/json", "application/xml"})
    void cycleDeVie(String format) throws Exception {
        boolean xml = format.endsWith("xml");
        String liste = request("GET", "", format, "", 200);
        assertEquals(3, Pattern.compile(xml ? "<compte>" : "\"id\":").matcher(liste).results().count());
        assertTrue(request("GET", "/1", format, "", 200).contains("EPARGNE"));
        String data = xml
                ? "<compte><solde>5000</solde><dateCreation>2024-10-30</dateCreation><type>COURANT</type></compte>"
                : """
                  {"solde":5000,"dateCreation":"2024-10-30","type":"COURANT"}
                  """;
        String result = request("POST", "", format, data, 200);
        var id = Pattern.compile(xml ? "<id>([0-9]+)" : "\"id\":([0-9]+)").matcher(result);
        assertTrue(id.find());
        String path = "/" + id.group(1);
        assertTrue(request("GET", path, format, "", 200).contains("5000"));
        request("PUT", path, format, data.replace("5000", "6250").replace("COURANT", "EPARGNE"), 200);
        String saved = request("GET", path, format, "", 200);
        assertTrue(saved.contains("6250") && saved.contains("EPARGNE") && saved.contains("2024-10-30"), saved);
        assertTrue(request("DELETE", path, format, "", 204).isEmpty());
        request("GET", path, format, "", 404);
        request("PUT", path, format, data, 404);
        request("DELETE", path, format, "", 404);
    }

    @Test
    void donneesIncompletes() throws Exception {
        request("POST", "", "application/json", "{}", 400);
    }

    @Test
    void formatDeSortieNonDisponible() throws Exception {
        request("GET", "", "text/plain", "", 406);
    }

    @Test
    void corpsNonPrisEnCharge() throws Exception {
        request("POST", "", "text/plain", "test", 415);
    }
}

