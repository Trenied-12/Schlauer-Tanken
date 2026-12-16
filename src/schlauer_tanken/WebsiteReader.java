package schlauer_tanken;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;


public class WebsiteReader {

    public String getHTMLCode() {

        try {

            String url = "https://ich-tanke.de/tankstellen/super-e5/umkreis/soltau/" 
                    + AppValues.searchArea + "km/";

            HttpClient client = HttpClient.newHttpClient();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0")
                    .GET()
                    .build();

            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());

            String html = response.body();

            int start = html.indexOf("<div id=\"search-result\">");
            int end = html.indexOf("</ul>", start);

            if (start != -1 && end != -1) {
                return html.substring(start, end);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }
    
    public String[][] filterData() {

        WebsiteReader reader = new WebsiteReader();
        String html = reader.getHTMLCode();

        List<String[]> result = new ArrayList<>();

        Document doc = Jsoup.parse(html);

        Elements tankstellen = doc.select("li[id^=tankstelle-]");
        
        for (Element t : tankstellen) {

            String preis = t.select(".preis1 .zahl").text().replace(",", ".");

            String name = t.select(".tankstelle h4 a").text();

            String adresse = t.select(".tankstelle p").first().ownText().split("·")[0].trim();

            String ort = t.select(".tankstelle p a").text();

            String offen = t.select(".tankstelle p span.o1").attr("title");
            
            if(preis.isEmpty() || name.isEmpty() || adresse.isEmpty() || ort.isEmpty() || offen.isEmpty()) {
            	continue;
            }
            
            result.add(new String[]{
                    preis,
                    name,
                    adresse,
                    ort,
                    offen
            });
        }

        return result.toArray(new String[0][0]);
    }
}