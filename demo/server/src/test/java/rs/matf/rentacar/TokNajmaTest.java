package rs.matf.rentacar;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import rs.matf.rentacar.model.StatusIznajmljivanja;
import rs.matf.rentacar.repozitorijum.IznajmljivanjeRepozitorijum;
import rs.matf.rentacar.servis.PlanerZadataka;

/** Prolazi kroz slučajeve upotrebe Preuzimanje i Vraćanje preko REST API-ja, nad demo podacima. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TokNajmaTest {
    private static final String ISPRAVAN_ZAPISNIK = """
            {"kilometraza": 42160, "nivoGoriva": 8, "opremaKompletna": true, "ostecenja": ["Ogrebotina na braniku"]}""";

    @Autowired
    MockMvc mvc;
    @Autowired
    PlanerZadataka planer;
    @Autowired
    IznajmljivanjeRepozitorijum iznajmljivanja;
    @Value("${demo.lozinka}")
    String lozinka;
    String token;

    @BeforeEach
    void prijava() throws Exception {
        token = prijavi("ana@primer.rs");
    }

    @Test
    void osnovniTokPreuzimanjaIVracanja() throws Exception {
        int id = rezervacija("100000001");
        dokumenta(id, 400).andExpect(jsonPath("$.ugovor.dozvoljenaKilometraza").value(600));
        salji(id, "uplata", "{\"nacin\": \"KARTICA\"}").andExpect(status().isOk());
        salji(id, "potpis-ugovora", "{}").andExpect(jsonPath("$.ugovor.potpisan").value(true));
        salji(id, "zapisnik", ISPRAVAN_ZAPISNIK).andExpect(jsonPath("$.preuzimanje.ostecenja.length()").value(1));
        salji(id, "potpis-zapisnika", "{}").andExpect(status().isOk());
        salji(id, "primopredaja", "{}").andExpect(jsonPath("$.status").value("AKTIVAN"))
                .andExpect(jsonPath("$.vozilo.status").value("IZNAJMLJENO"));

        // 700 km je 100 km preko granice, a nedostaju dve osmine goriva
        vracanje(id, 42860, 6, "[]").andExpect(jsonPath("$.obracun.kilometraza").value(10.0))
                .andExpect(jsonPath("$.obracun.gorivo").value(15.0))
                .andExpect(jsonPath("$.obracun.ukupno").value(25.0));
        odbijeno(salji(id, "vracanje/potpis", "{}"), "Prvo naplatite");
        salji(id, "vracanje/uplata", "{\"nacin\": \"GOTOVINA\"}").andExpect(status().isOk());
        odbijeno(vracanje(id, 42860, 8, "[]"), "već rešeni");
        odbijeno(salji(id, "vracanje/zatvaranje", "{}"), "nije potpisan");
        salji(id, "vracanje/potpis", "{}").andExpect(status().isOk());
        salji(id, "vracanje/zatvaranje", "{}").andExpect(jsonPath("$.status").value("ZAVRSEN"))
                .andExpect(jsonPath("$.vozilo.status").value("DOSTUPNO"))
                .andExpect(jsonPath("$.vozilo.kilometraza").value(42860));

        proveriPdf(id, "ugovor", "Petar Petrović");
        proveriPdf(id, "racun", "135,00 €");
        proveriPdf(id, "zapisnik-preuzimanje", "Ogrebotina na braniku");
        proveriPdf(id, "zapisnik-vracanje", "Zapisnik o vraćanju vozila");
        proveriPdf(id, "racun-troskovi", "25,00 €");
    }

    @Test
    void koraciNeMoguDaSePreskoce() throws Exception {
        int id = rezervacija("100000001");
        odbijeno(salji(id, "uplata", "{\"nacin\": \"KARTICA\"}"), "Ugovor još nije napravljen");
        odbijeno(salji(id, "primopredaja", "{}"), "Ugovor još nije napravljen");
        dokumenta(id, 400);
        odbijeno(salji(id, "potpis-ugovora", "{}"), "Uplata nije evidentirana");
        odbijeno(salji(id, "zapisnik", ISPRAVAN_ZAPISNIK), "Ugovor još nije potpisan");
        salji(id, "uplata", "{\"nacin\": \"KARTICA\"}");
        odbijeno(salji(id, "uplata", "{\"nacin\": \"KARTICA\"}"), "već plaćen");
        odbijeno(salji(id, "otkazivanje", "{\"razlog\": \"Predomislio se\"}"), "ne može da se otkaže");
        salji(id, "potpis-ugovora", "{}");
        odbijeno(salji(id, "primopredaja", "{}"), "Zapisnik o stanju vozila nije unet");
        odbijeno(salji(id, "zapisnik", ISPRAVAN_ZAPISNIK.replace("42160", "100")), "ne može biti manja");
        salji(id, "zapisnik", ISPRAVAN_ZAPISNIK);
        odbijeno(salji(id, "primopredaja", "{}"), "još nije potpisan");
        // A5: nepotpisan zapisnik se dopunjuje, a potpisan više ne
        salji(id, "zapisnik", ISPRAVAN_ZAPISNIK.replace("[\"Ogr", "[\"Felna\", \"Ogr"))
                .andExpect(jsonPath("$.preuzimanje.ostecenja.length()").value(2));
        salji(id, "potpis-zapisnika", "{}");
        odbijeno(salji(id, "zapisnik", ISPRAVAN_ZAPISNIK), "ne može da se menja");
    }

    @Test
    void dozvolaMoraDaVaziDoKrajaNajma() throws Exception {
        int id = rezervacija("100000001");
        odbijeno(dokumenta(id, 1), "ne važi do kraja najma");
        salji(id, "otkazivanje", "{\"razlog\": \"Neispravna dokumenta\"}")
                .andExpect(jsonPath("$.status").value("OTKAZANO"));
        odbijeno(dokumenta(id, 400), "samo za rezervaciju");
    }

    @Test
    void neispravnoVoziloSeMenjaIstomIliVisomKategorijomPoIstojCeni() throws Exception {
        int id = rezervacija("100000002");
        odbijeno(dokumenta(id, 400), "zamensko vozilo");
        String odgovor = uzmi("/api/najmovi/" + id + "/zamenska-vozila")
                .andExpect(jsonPath("$[*].kategorija").value(org.hamcrest.Matchers.containsInAnyOrder("SUV", "Limuzina")))
                .andReturn().getResponse().getContentAsString();
        int zamena = JsonPath.read(odgovor, "$[0].id");
        salji(id, "zamena", "{\"voziloId\": " + zamena + "}").andExpect(jsonPath("$.vozilo.id").value(zamena))
                .andExpect(jsonPath("$.ukupnaCena").value(110.0));
        dokumenta(id, 400).andExpect(status().isOk());
    }

    @Test
    void rezervacijaNaSalteruIDvostrukaRezervacija() throws Exception {
        LocalDateTime od = LocalDateTime.now().plusMinutes(5).withNano(0);
        String ponuda = uzmi("/api/ponuda?pocetak=" + od + "&kraj=" + od.plusDays(2) + "&kategorija=Limuzina")
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].ukupno").value(140.0))
                .andReturn().getResponse().getContentAsString();
        int vozilo = JsonPath.read(ponuda, "$[0].vozilo.id");
        String period = "\"voziloId\": " + vozilo + ", \"pocetak\": \"" + od + "\", \"kraj\": \"" + od.plusDays(2) + "\"}";
        String novi = "{\"noviKupac\": {\"ime\": \"Novi\", \"prezime\": \"Kupac\", \"datumRodjenja\": \"1999-01-01\", "
                + "\"telefon\": \"060\", \"email\": \"novi@primer.rs\", \"brojVozackeDozvole\": \"200000001\"}, ";
        odbijeno(posalji("/api/rezervacije", novi.replace("1999", "2015") + period), "punoletan");
        posalji("/api/rezervacije", novi + period).andExpect(jsonPath("$.status").value("REZERVISANO"));
        odbijeno(posalji("/api/rezervacije", "{\"kupacId\": " + kupac("100000003") + ", " + period), "više nije dostupno");
    }

    @Test
    void kupacSaDugomNeMozeDaRezervise() throws Exception {
        LocalDateTime od = LocalDateTime.now().plusMinutes(5).withNano(0);
        odbijeno(posalji("/api/rezervacije", "{\"kupacId\": " + kupac("100000004") + ", \"voziloId\": 1, \"pocetak\": \""
                + od + "\", \"kraj\": \"" + od.plusDays(1) + "\"}"), "neizmiren dug");
    }

    @Test
    void kasnjenjeStetaIDug() throws Exception {
        int id = poUgovoru("0001", "KASNI");
        vracanje(id, 34000, 8, "[]").andExpect(jsonPath("$.obracun.penal").value(13.5))
                .andExpect(jsonPath("$.nalogZaPopravku").doesNotExist());
        String steta = "[{\"opis\": \"Ulubljena vrata\", \"procena\": 120}]";
        odbijeno(vracanje(id, 34000, 8, steta), "Izaberite mehaničara");
        int mehanicar = JsonPath.read(uzmi("/api/mehanicari").andReturn().getResponse().getContentAsString(), "$[0].id");
        vracanje(id, 34000, 8, steta + ", \"mehanicarId\": " + mehanicar)
                .andExpect(jsonPath("$.obracun.ukupno").value(133.5))
                .andExpect(jsonPath("$.vozilo.status").value("NEISPRAVNO"))
                .andExpect(jsonPath("$.nalogZaPopravku").exists());
        salji(id, "vracanje/dug", "{\"razlog\": \"Kupac osporava iznos\"}")
                .andExpect(jsonPath("$.kupac.dug").value(133.5)).andExpect(jsonPath("$.obracun.ishod").value("DUG"));
        salji(id, "vracanje/potpis", "{}");
        salji(id, "vracanje/zatvaranje", "{}").andExpect(jsonPath("$.status").value("ZAVRSEN"))
                .andExpect(jsonPath("$.vozilo.status").value("NEISPRAVNO"));
    }

    @Test
    void vracanjeBezTroskova() throws Exception {
        int id = poUgovoru("0002", "AKTIVAN");
        vracanje(id, 58400, 8, "[]").andExpect(jsonPath("$.obracun.ishod").value("BEZ_TROSKOVA"));
        salji(id, "vracanje/potpis", "{}").andExpect(status().isOk());
        salji(id, "vracanje/zatvaranje", "{}").andExpect(jsonPath("$.vozilo.status").value("DOSTUPNO"));
    }

    @Test
    void planerOtkazujeNepreuzetuRezervaciju() throws Exception {
        int id = rezervacija("100000001");
        var i = iznajmljivanja.findById((long) id).orElseThrow();
        i.setPocetak(LocalDateTime.now().minusHours(3));
        iznajmljivanja.flush();
        planer.proveri();
        assertTrue(i.getStatus() == StatusIznajmljivanja.OTKAZANO);
    }

    @Test
    void pristupImaSamoZaposleni() throws Exception {
        mvc.perform(get("/api/najmovi")).andExpect(status().isUnauthorized());
        token = prijavi("marko@primer.rs");
        uzmi("/api/najmovi").andExpect(status().isForbidden());
        mvc.perform(post("/api/prijava").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"ana@primer.rs\", \"lozinka\": \"pogresna\"}")).andExpect(status().isUnauthorized());
    }

    // ---- pomoćne metode
    private String prijavi(String email) throws Exception {
        return JsonPath.read(mvc.perform(post("/api/prijava").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\", \"lozinka\": \"" + lozinka + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.token");
    }

    private ResultActions uzmi(String putanja) throws Exception {
        return mvc.perform(get(putanja).header("Authorization", "Bearer " + token));
    }

    private ResultActions posalji(String putanja, String telo) throws Exception {
        return mvc.perform(post(putanja).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(telo));
    }

    private ResultActions salji(int id, String korak, String telo) throws Exception {
        return posalji("/api/najmovi/" + id + "/" + korak, telo);
    }

    private static void odbijeno(ResultActions r, String poruka) throws Exception {
        r.andExpect(status().isConflict()).andExpect(jsonPath("$.poruka").value(containsString(poruka)));
    }

    private int rezervacija(String vozacka) throws Exception {
        return JsonPath.read(uzmi("/api/kupci?vozacka=" + vozacka).andReturn().getResponse().getContentAsString(),
                "$.rezervacije[0].id");
    }

    private int kupac(String vozacka) throws Exception {
        return JsonPath.read(uzmi("/api/kupci?vozacka=" + vozacka).andReturn().getResponse().getContentAsString(),
                "$.kupac.id");
    }

    private int poUgovoru(String broj, String status) throws Exception {
        return JsonPath.read(uzmi("/api/najmovi/po-ugovoru?broj=" + LocalDate.now().getYear() + "-" + broj)
                .andExpect(jsonPath("$.status").value(status)).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions dokumenta(int id, int vaziDana) throws Exception {
        return salji(id, "dokumenta", "{\"vozackaVaziDo\": \"" + LocalDate.now().plusDays(vaziDana)
                + "\", \"dokumentaIspravna\": true}");
    }

    private ResultActions vracanje(int id, int km, int gorivo, String ostecenja) throws Exception {
        return salji(id, "vracanje/zapisnik", "{\"vreme\": \"" + LocalDateTime.now().withNano(0) + "\", \"kilometraza\": " + km
                + ", \"nivoGoriva\": " + gorivo + ", \"opremaKompletna\": true, \"novaOstecenja\": " + ostecenja + "}");
    }

    private void proveriPdf(int id, String vrsta, String sadrzaj) throws Exception {
        byte[] pdf = uzmi("/api/najmovi/" + id + "/dokumenti/" + vrsta).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        String tekst = new PdfTextExtractor(new PdfReader(pdf)).getTextFromPage(1);
        assertTrue(tekst.contains(sadrzaj), vrsta + ": " + tekst);
    }
}
