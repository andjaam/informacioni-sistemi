package rs.matf.rentacar.servis;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.openpdf.text.*;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.matf.rentacar.model.*;
import rs.matf.rentacar.repozitorijum.ObracunRepozitorijum;

/** Generiše ugovor, zapisnike i račune u PDF formatu. */
@Service
@Transactional(readOnly = true)
public class DokumentServis {
    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final DateTimeFormatter VREME = DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm");

    private final NajamServis najmovi;
    private final ObracunRepozitorijum obracuni;
    private final Tarifa tarifa;

    DokumentServis(NajamServis najmovi, ObracunRepozitorijum obracuni, Tarifa tarifa) {
        this.najmovi = najmovi;
        this.obracuni = obracuni;
        this.tarifa = tarifa;
    }

    public byte[] napravi(Long id, String vrsta) {
        Iznajmljivanje i = najmovi.nadji(id);
        ByteArrayOutputStream izlaz = new ByteArrayOutputStream();
        Document d = new Document(PageSize.A4, 56, 56, 56, 56);
        PdfWriter.getInstance(d, izlaz);
        // Podaci se čitaju pre otvaranja, da greška ne ostavi prazan dokument.
        switch (vrsta) {
            case "ugovor" -> ugovor(d, i, najmovi.ugovor(i));
            case "racun" -> racun(d, i, najmovi.uplata(i, SvrhaUplate.NAJAM), null);
            case "racun-troskovi" -> racun(d, i, najmovi.uplata(i, SvrhaUplate.DODATNI_TROSKOVI), najmovi.obracun(i));
            case "zapisnik-preuzimanje" -> zapisnik(d, i, najmovi.pregled(i, TipPregleda.PREUZIMANJE));
            case "zapisnik-vracanje" -> zapisnik(d, i, najmovi.pregled(i, TipPregleda.VRACANJE));
            default -> throw new PoslovnaGreska("Nepoznat dokument.");
        }
        d.close();
        return izlaz.toByteArray();
    }

    private void ugovor(Document d, Iznajmljivanje i, Ugovor u) {
        naslov(d, "Ugovor o najmu vozila", "Broj " + u.getBroj() + ", " + u.getDatum().format(DATUM));
        Kupac k = i.getKupac();
        PdfPTable t = tabela();
        red(t, "Zakupac", k.punoIme());
        red(t, "Broj vozačke dozvole", k.getBrojVozackeDozvole() + ", važi do " + datum(k.getVozackaVaziDo()));
        red(t, "Telefon i mejl", k.getTelefon() + ", " + k.getEmail());
        vozilo(t, i.getVozilo());
        red(t, "Preuzimanje", vreme(i.getPocetak()) + ", poslovnica");
        red(t, "Vraćanje", vreme(i.getKraj()) + ", poslovnica");
        red(t, "Ukupna cena", iznos(i.getUkupnaCena()) + " (" + Tarifa.brojDana(i.getPocetak(), i.getKraj())
                + " × " + iznos(i.getCenaPoDanu()) + ")");
        red(t, "Dozvoljena kilometraža", u.getDozvoljenaKilometraza() + " km, preko toga "
                + iznos(u.getCenaPoKilometru()) + " po kilometru");
        d.add(t);
        pasus(d, "Gorivo: vozilo se vraća sa istom količinom goriva sa kojom je preuzeto.");
        pasus(d, "Kašnjenje: do " + tarifa.tolerancijaMinuta() + " minuta se ne naplaćuje. Svaki započeti sat preko "
                + "toga naplaćuje se " + tarifa.penalPoSatu().movePointRight(2).toBigInteger() + "% dnevne cene, a kašnjenje "
                + "duže od " + tarifa.dodatniDanPosleSati() + " sata kao dodatni dan.");
        pasus(d, "U slučaju kvara ili oštećenja zakupac odmah obaveštava poslovnicu.");
        potpisi(d);
    }

    private void racun(Document d, Iznajmljivanje i, Uplata u, Obracun o) {
        naslov(d, "Račun", "Broj R-" + u.getId() + ", " + vreme(u.getVreme()));
        PdfPTable t = tabela();
        red(t, "Kupac", i.getKupac().punoIme());
        red(t, "Ugovor", najmovi.ugovor(i).getBroj());
        vozilo(t, i.getVozilo());
        if (o == null) {
            red(t, "Najam", Tarifa.brojDana(i.getPocetak(), i.getKraj()) + " × " + iznos(i.getCenaPoDanu()));
        } else {
            troskovi(t, o);
        }
        red(t, "Način plaćanja", u.getNacin() == NacinPlacanja.KARTICA ? "Kartica" : "Gotovina");
        red(t, "Ukupno plaćeno", iznos(u.getIznos()));
        d.add(t);
    }

    private void zapisnik(Document d, Iznajmljivanje i, PregledVozila p) {
        boolean vracanje = p.getTip() == TipPregleda.VRACANJE;
        naslov(d, vracanje ? "Zapisnik o vraćanju vozila" : "Zapisnik o stanju vozila",
                "Ugovor " + najmovi.ugovor(i).getBroj() + ", " + vreme(p.getDatumVreme()));
        PdfPTable t = tabela();
        red(t, "Kupac", i.getKupac().punoIme());
        vozilo(t, i.getVozilo());
        red(t, "Kilometraža", p.getKilometraza() + " km");
        red(t, "Nivo goriva", p.getNivoGoriva() + "/8");
        red(t, "Oprema", p.isOpremaKompletna() ? "Kompletna (rezervni točak, prva pomoć, trougao)" : "Nije kompletna");
        if (p.getOstecenja().isEmpty()) {
            red(t, vracanje ? "Nova oštećenja" : "Postojeća oštećenja", "Nema");
        }
        for (Ostecenje o : p.getOstecenja()) {
            red(t, vracanje ? "Novo oštećenje" : "Postojeće oštećenje",
                    o.getOpis() + (vracanje ? ", procena " + iznos(o.getIznosStete()) : ""));
        }
        if (p.getNapomena() != null && !p.getNapomena().isBlank()) {
            red(t, "Napomena", p.getNapomena());
        }
        if (vracanje) {
            Obracun o = obracuni.findByIznajmljivanje(i).orElseThrow();
            troskovi(t, o);
            red(t, "Ukupno dodatni troškovi", iznos(o.getUkupno()) + switch (o.getIshod()) {
                case NAPLACEN -> ", naplaćeno";
                case DUG -> ", evidentirano kao dug";
                default -> "";
            });
        }
        d.add(t);
        potpisi(d);
    }

    private static void troskovi(PdfPTable t, Obracun o) {
        red(t, "Kašnjenje (" + o.getMinutaKasnjenja() + " min)", iznos(o.getPenal()));
        red(t, "Dopuna goriva", iznos(o.getGorivo()));
        red(t, "Prekoračena kilometraža (" + o.getPrekoraceniKilometri() + " km)", iznos(o.getKilometraza()));
        red(t, "Šteta", iznos(o.getSteta()));
    }

    private static void vozilo(PdfPTable t, Vozilo v) {
        red(t, "Vozilo", v.naziv() + " (" + v.getGodiste() + "), " + v.getRegistarskaOznaka());
    }

    // ---- izgled. Cp1250 sadrži sva naša slova.
    private static Font font(float velicina, int stil) {
        return FontFactory.getFont(FontFactory.HELVETICA, "Cp1250", velicina, stil);
    }

    private static void naslov(Document d, String naslov, String podnaslov) {
        d.open();
        d.add(new Paragraph("RENT-A-CAR", font(11, Font.BOLD)));
        Paragraph n = new Paragraph(naslov, font(20, Font.BOLD));
        n.setSpacingBefore(18);
        d.add(n);
        Paragraph p = new Paragraph(podnaslov, font(11, Font.NORMAL));
        p.setSpacingAfter(18);
        d.add(p);
    }

    private static PdfPTable tabela() {
        PdfPTable t = new PdfPTable(new float[] {2, 3});
        t.setWidthPercentage(100);
        t.setSpacingAfter(16);
        return t;
    }

    private static void red(PdfPTable t, String naziv, String vrednost) {
        for (Phrase f : new Phrase[] {new Phrase(naziv, font(10, Font.NORMAL)), new Phrase(vrednost, font(10, Font.BOLD))}) {
            PdfPCell c = new PdfPCell(f);
            c.setBorder(Rectangle.BOTTOM);
            c.setBorderColor(new Color(200, 200, 200));
            c.setPadding(7);
            t.addCell(c);
        }
    }

    private static void pasus(Document d, String tekst) {
        Paragraph p = new Paragraph(tekst, font(10, Font.NORMAL));
        p.setSpacingAfter(6);
        d.add(p);
    }

    private static void potpisi(Document d) {
        PdfPTable t = new PdfPTable(2);
        t.setWidthPercentage(100);
        t.setSpacingBefore(50);
        for (String s : new String[] {"Kupac", "Za agenciju"}) {
            PdfPCell c = new PdfPCell(new Phrase("______________________\n" + s, font(10, Font.NORMAL)));
            c.setBorder(Rectangle.NO_BORDER);
            t.addCell(c);
        }
        d.add(t);
    }

    private static String iznos(BigDecimal b) {
        return b.setScale(2, java.math.RoundingMode.HALF_UP).toString().replace('.', ',') + " €";
    }

    private static String vreme(LocalDateTime v) {
        return v.format(VREME);
    }

    private static String datum(LocalDate v) {
        return v.format(DATUM);
    }
}
