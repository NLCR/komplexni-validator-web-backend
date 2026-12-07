package nkp.pspValidator.web.backend.result_service;

import org.json.JSONObject;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.*;

/**
 * Ocekavane hodnoty podle validationProtocol.xsd a skutecneho protokolu CLI 3.0-beta (validace de01bdfa,
 * e-monografie 3.0 z noci 2026-12-07: verdict="INVALID", problems ERROR=9 INFO=293 WARNING=47 total=349,
 * shodne s radkem "Celkem: 349 problemu (293x INFO, 47x WARNING, 9x ERROR), balik je: nevalidni" v textovem logu).
 */
public class ProtocolSummaryTest {

    private static final String NS = "xmlns=\"http://www.nkp.cz/pspValidator/3.0/validationProtocol\"";

    private static JSONObject read(String xml) throws Exception {
        return ProtocolSummary.read(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void packageProtocolInvalid() throws Exception {
        JSONObject s = read("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>\n"
                + "<protocol " + NS + " type=\"package\">\n"
                + "  <validator buildDate=\"2026-12-07\" version=\"3.0-beta\"/>\n"
                + "  <fdmf type=\"E-monografie\" version=\"3.0\"/>\n"
                + "  <package><file fileName=\"emo-3.0-pdf\" parentDir=\"/x\"/></package>\n"
                + "  <summary durationMs=\"525\" finishTime=\"2026-12-07T20:26:15\" startTime=\"2026-12-07T20:26:14\" verdict=\"INVALID\">\n"
                + "    <problems ERROR=\"9\" INFO=\"293\" WARNING=\"47\" total=\"349\"/>\n"
                + "  </summary>\n"
                + "  <sections><section name=\"s\"><summary durationMs=\"7\"><problems ERROR=\"1\" total=\"1\"/></summary></section></sections>\n"
                + "</protocol>");
        assertEquals("INVALID", s.getString("verdict"));
        JSONObject p = s.getJSONObject("problems");
        assertEquals(349, p.getInt("total"));
        assertEquals(9, p.getInt("ERROR"));
        assertEquals(47, p.getInt("WARNING"));
        assertEquals(293, p.getInt("INFO"));
        assertEquals(2, s.length());
        assertEquals(4, p.length());
    }

    @Test
    public void validWithMissingLevelsAsZero() throws Exception {
        JSONObject s = read("<protocol " + NS + " type=\"package\"><summary verdict=\"VALID\"><problems INFO=\"3\" total=\"3\"/></summary></protocol>");
        assertEquals("VALID", s.getString("verdict"));
        JSONObject p = s.getJSONObject("problems");
        assertEquals(3, p.getInt("total"));
        assertEquals(0, p.getInt("ERROR"));
        assertEquals(0, p.getInt("WARNING"));
        assertEquals(3, p.getInt("INFO"));
    }

    @Test
    public void nestedSectionSummaryIsNotTheProtocolSummary() throws Exception {
        //souhrn sekce (hloubka 4) pred souhrnem protokolu se nesmi vzit
        JSONObject s = read("<protocol " + NS + " type=\"package\"><sections><section><summary verdict=\"VALID\"><problems ERROR=\"0\" total=\"0\"/></summary></section></sections>"
                + "<summary verdict=\"INVALID\"><problems ERROR=\"2\" total=\"2\"/></summary></protocol>");
        assertEquals("INVALID", s.getString("verdict"));
        assertEquals(2, s.getJSONObject("problems").getInt("ERROR"));
    }

    @Test
    public void summaryWithoutVerdictOrProblems() throws Exception {
        JSONObject s = read("<protocol " + NS + " type=\"metadataFile\"><summary durationMs=\"1\"/></protocol>");
        assertFalse(s.has("verdict"));
        assertFalse(s.has("problems"));
    }

    @Test(expected = ProtocolSummary.NotAvailableException.class)
    public void protocolWithoutSummary() throws Exception {
        read("<protocol " + NS + " type=\"package\"><validator version=\"3.0\"/></protocol>");
    }

    @Test(expected = ProtocolSummary.NotAvailableException.class)
    public void truncatedProtocol() throws Exception {
        //protokol, ktery se teprve zapisuje
        read("<protocol " + NS + " type=\"package\"><validator version=\"3.0\"/><pack");
    }

    @Test(expected = ProtocolSummary.NotAvailableException.class)
    public void otherXml() throws Exception {
        read("<mods xmlns=\"http://www.loc.gov/mods/v3\"><summary verdict=\"VALID\"><problems total=\"0\"/></summary></mods>");
    }

    @Test(expected = ProtocolSummary.NotAvailableException.class)
    public void entitiesFromDtdAreNotExpanded() throws Exception {
        //DTD se nezpracovava (ochrana proti XXE): entita z DTD se nerozvine a protokol se odmitne
        read("<?xml version=\"1.0\"?><!DOCTYPE protocol [<!ENTITY x \"VALID\">]>"
                + "<protocol " + NS + "><summary verdict=\"&x;\"><problems total=\"0\"/></summary></protocol>");
    }
}
