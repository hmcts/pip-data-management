package uk.gov.hmcts.reform.pip.data.management.service.filegeneration;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.io.IOUtils;
import org.assertj.core.api.SoftAssertions;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

class EtDailyListFileConverterTest {
    private static final String CONTENT_DATE = "20 October 2022";
    private static final String ENGLISH = "ENGLISH";
    private static final String REGION_NAME = "Test region";
    private static final String LINK_MESSAGE = "Link does not match";

    private static final String LINK_CLASS = "govuk-link";
    private static final String HREF = "href";
    private static final String BODY_CLASS = "govuk-body";

    private final EtDailyListFileConverter converter = new EtDailyListFileConverter();

    @Test
    void testSuccessfulConversion() throws IOException {
        Map<String, String> metaData = Map.of("contentDate", CONTENT_DATE,
                                              "language", ENGLISH,
                                              "region", REGION_NAME,
                                              "listType", "ET_DAILY_LIST"
        );
        Map<String, Object> language = handleLanguage();
        JsonNode input = getInput("/mocks/etDailyList.json");

        String result = converter.convert(input, metaData, language);
        Document doc = Jsoup.parse(result);
        SoftAssertions softly = new SoftAssertions();

        softly.assertThat(doc.getElementsByTag("h2"))
            .as("Incorrect h2 element")
            .hasSize(3)
            .extracting(Element::text)
            .containsExactly(
                "Employment Tribunal Daily Hearing List: " + REGION_NAME,
                "Venue: Leicester Crown Court",
                "Venue: Nottingham Justice Centre"
            );

        softly.assertThat(doc.getElementsByClass(LINK_CLASS).get(0)
                              .getElementsByTag("a").get(0)
                              .attr(HREF))
            .as(LINK_MESSAGE)
            .isEqualTo("https://www.find-court-tribunal.service.gov.uk/");

        softly.assertThat(doc.getElementsByClass(BODY_CLASS).get(0).text())
            .as(LINK_MESSAGE)
            .isEqualTo("Find contact details and other information about courts and tribunals in England "
                           + "and Wales, and some non-devolved tribunals in Scotland.");

        softly.assertThat(doc.getElementsByTag("h3"))
            .as("Incorrect h3 element")
            .hasSize(3)
            .extracting(Element::text)
            .containsExactly(
                "Court 1",
                "Suite 2",
                "Room 3"
            );

        softly.assertThat(doc.getElementById("content-date").text())
            .as("Incorrect content date")
            .isEqualTo("List for " + CONTENT_DATE);

        softly.assertThat(doc.getElementById("publication-date").text())
            .as("Incorrect publication date")
            .isEqualTo("Last updated 13 February 2022 at 9:30am");

        softly.assertThat(doc.getElementsByTag("th"))
            .as("Incorrect table headers")
            .hasSize(21)
            .extracting(Element::text)
            .startsWith("Start Time",
                        "Duration",
                        "Case Number",
                        "Claimant",
                        "Respondent",
                        "Hearing Type",
                        "Hearing Platform"
            );

        softly.assertAll();
    }

    @Test
    void testEtDailyListTableContents() throws IOException {
        Map<String, String> metaData = Map.of("contentDate", CONTENT_DATE,
                                              "language", ENGLISH,
                                              "region", REGION_NAME,
                                              "listType", "ET_DAILY_LIST"
        );
        Map<String, Object> language = handleLanguage();
        JsonNode input = getInput("/mocks/etDailyList.json");

        String result = converter.convert(input, metaData, language);
        Document doc = Jsoup.parse(result);

        assertThat(doc.getElementsByTag("td"))
            .as("Incorrect table contents")
            .hasSize(35)
            .extracting(Element::text)
            .startsWith("9:30am",
                        "2 hours [2 of 3]",
                        "12341234",
                        "Mr T Test Surname",
                        "Capt. T Test Surname 2",
                        "This is a hearing type",
                        "This is a sitting channel"
            );
    }

    private JsonNode getInput(String resourcePath) throws IOException {
        try (InputStream inputStream = getClass().getResourceAsStream(resourcePath)) {
            String inputRaw = IOUtils.toString(inputStream, Charset.defaultCharset());
            return new ObjectMapper().readTree(inputRaw);
        }
    }

    private Map<String, Object> handleLanguage() throws IOException {
        try (InputStream languageFile = Thread.currentThread()
            .getContextClassLoader().getResourceAsStream("templates/languages/en/etDailyList.json")) {
            return new ObjectMapper().readValue(
                Objects.requireNonNull(languageFile).readAllBytes(), new TypeReference<>() {
                });
        }
    }
}
