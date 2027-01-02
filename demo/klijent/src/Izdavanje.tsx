// Slučaj upotrebe "Preuzimanje vozila". Komentari navode korake iz dokumentacije.
import { type FormEvent, useState } from 'react'
import { api, type Kupac, type Nacin, type Najam, otvoriDokument, type Vozilo } from './api'
import { NovaRezervacija } from './NovaRezervacija'
import { evro, Greska, IzborGoriva, IzborPlacanja, km, Oznaka, Panel, Polje, UnosRazloga, useRadnja, vreme } from './zajednicko'

export function Izdavanje() {
  const [vozacka, postaviVozacku] = useState('')
  const [kupac, postaviKupca] = useState<Kupac | null>(null)
  const [rezervacije, postaviRezervacije] = useState<Najam[]>([])
  const [najam, postaviNajam] = useState<Najam | null>(null)
  const [nova, postaviNovu] = useState(false)
  const [poruka, postaviPoruku] = useState('')
  const { greska, uToku, izvrsi } = useRadnja()

  // Koraci 2-4: pretraga po broju vozačke dozvole
  const pronadji = (e: FormEvent) => {
    e.preventDefault()
    izvrsi(async () => {
      const r = await api<{ kupac: Kupac | null; rezervacije: Najam[] }>('/kupci?vozacka=' + encodeURIComponent(vozacka.trim()))
      postaviKupca(r.kupac)
      postaviRezervacije(r.rezervacije)
      postaviNajam(r.rezervacije.length === 1 ? r.rezervacije[0] : null)
      postaviNovu(false)
      postaviPoruku(!r.kupac ? 'Kupac nije pronađen. Možete napraviti rezervaciju na šalteru i uneti novog kupca.'
        : !r.rezervacije.length ? `${r.kupac.ime} ${r.kupac.prezime} nema rezervaciju za danas. Možete napraviti rezervaciju na šalteru.`
        : '')
    })
  }

  return (
    <>
      <form className="pretraga" onSubmit={pronadji}>
        <Polje naziv="Broj vozačke dozvole">
          <input value={vozacka} onChange={(e) => postaviVozacku(e.target.value)} required inputMode="numeric" autoFocus />
        </Polje>
        <button className="glavno" disabled={uToku}>Pronađi</button>
        <button type="button" className="desno" onClick={() => { postaviNovu(true); postaviNajam(null); postaviRezervacije([]); postaviPoruku('') }}>
          Nova rezervacija na šalteru
        </button>
      </form>
      <Greska tekst={greska} />
      {poruka && <p className="poruka">{poruka}</p>}

      {nova && <NovaRezervacija kupac={kupac} vozacka={vozacka} odustani={() => postaviNovu(false)} uspeh={(n) => {
        postaviNovu(false)
        postaviKupca(n.kupac)
        postaviNajam(n)
      }} />}

      {rezervacije.length > 1 && !najam && (
        <Panel naslov="Rezervacije za danas">
          <ul className="lista">
            {rezervacije.map((r) => (
              <li key={r.id}>
                {r.vozilo.naziv}, {vreme(r.pocetak)} – {vreme(r.kraj)}
                <button onClick={() => postaviNajam(r)}>Izaberi</button>
              </li>
            ))}
          </ul>
        </Panel>
      )}

      {najam && <Primopredaja key={najam.id} najam={najam} promeni={postaviNajam} />}
    </>
  )
}

function Primopredaja({ najam, promeni }: { najam: Najam; promeni: (n: Najam) => void }) {
  const { kupac, vozilo, ugovor, uplata, preuzimanje } = najam
  const [vaziDo, postaviVaziDo] = useState(kupac.vozackaVaziDo ?? '')
  const [provereno, postaviProvereno] = useState(false)
  const [nacin, postaviNacin] = useState<Nacin>('KARTICA')
  const [otkazivanje, postaviOtkazivanje] = useState(false)
  const { greska, uToku, izvrsi } = useRadnja()

  const korak = (putanja: string, telo: unknown = {}) =>
    izvrsi(async () => promeni(await api<Najam>(`/najmovi/${najam.id}/${putanja}`, telo)))
  const stampaj = (vrsta: string) => izvrsi(() => otvoriDokument(najam.id, vrsta))

  if (najam.status === 'OTKAZANO') {
    return <p className="poruka">Rezervacija {najam.id} je otkazana. Razlog: {najam.razlogOtkazivanja}.</p>
  }
  if (najam.status !== 'REZERVISANO') {
    return (
      <p className="poruka uspeh">
        Vozilo {vozilo.naziv} ({vozilo.registarskaOznaka}) je izdato. Kupac: {kupac.ime} {kupac.prezime}, ugovor {ugovor?.broj},
        rok za vraćanje {vreme(najam.kraj)}.
      </p>
    )
  }

  const voziloSpremno = vozilo.status === 'DOSTUPNO'
  return (
    <>
      <div className="mreza">
        {/* Koraci 6-7 */}
        <Panel naslov="Kupac" gotovo={!!ugovor}>
          <div className="polja">
            <Polje naziv="Ime i prezime"><input value={`${kupac.ime} ${kupac.prezime}`} disabled /></Polje>
            <Polje naziv="Telefon"><input value={kupac.telefon} disabled /></Polje>
            <Polje naziv="Adresa elektronske pošte"><input value={kupac.email} disabled /></Polje>
            <Polje naziv="Dozvola važi do">
              <input type="date" value={vaziDo} disabled={!!ugovor} onChange={(e) => postaviVaziDo(e.target.value)} />
            </Polje>
          </div>
          {!ugovor && (
            <div className="radnje">
              <label className="kvacica">
                <input type="checkbox" checked={provereno} onChange={(e) => postaviProvereno(e.target.checked)} />
                Lična karta i vozačka dozvola su proverene
              </label>
              <button disabled={uToku || !vaziDo || !provereno || !voziloSpremno}
                onClick={() => korak('dokumenta', { vozackaVaziDo: vaziDo, dokumentaIspravna: provereno })}>
                Potvrdi dokumenta
              </button>
            </div>
          )}
        </Panel>

        <Panel naslov="Rezervacija">
          <dl>
            <dt>Broj rezervacije</dt><dd>{najam.id}</dd>
            <dt>Vozilo</dt><dd>{vozilo.naziv}, {vozilo.registarskaOznaka} {!voziloSpremno && <Oznaka status={vozilo.status} />}</dd>
            <dt>Period</dt><dd>{vreme(najam.pocetak)} – {vreme(najam.kraj)}</dd>
            <dt>Ukupna cena</dt><dd><strong>{evro(najam.ukupnaCena)}</strong> ({najam.brojDana} × {evro(najam.cenaPoDanu)})</dd>
            {ugovor && <><dt>Ugovor</dt><dd>{ugovor.broj}</dd></>}
          </dl>
          {!voziloSpremno && !ugovor && <Zamena najam={najam} zameni={(id) => korak('zamena', { voziloId: id })} />}
        </Panel>

        {/* Koraci 8-15 */}
        <Panel naslov="Naplata i ugovor" gotovo={ugovor?.potpisan}>
          <IzborPlacanja vrednost={uplata ?? nacin} promeni={postaviNacin} disabled={!ugovor || !!uplata} />
          <div className="radnje">
            <button disabled={uToku || !ugovor || !!uplata} onClick={() => korak('uplata', { nacin })}>
              {uplata ? 'Uplata je evidentirana' : 'Evidentiraj uplatu'}
            </button>
            <button disabled={uToku || !uplata} onClick={() => stampaj('ugovor')}>Štampaj ugovor</button>
            <button disabled={uToku || !uplata} onClick={() => stampaj('racun')}>Štampaj račun</button>
          </div>
          <label className="kvacica">
            <input type="checkbox" checked={!!ugovor?.potpisan} disabled={uToku || !uplata || ugovor?.potpisan} onChange={() => korak('potpis-ugovora')} />
            Ugovor je potpisan
          </label>
        </Panel>

        {/* Koraci 16-19 */}
        <Panel naslov="Zapisnik o stanju vozila" gotovo={preuzimanje?.potpisan}>
          <Zapisnik key={vozilo.id} najam={najam} uToku={uToku} sacuvaj={(z) => korak('zapisnik', z)} />
          <div className="radnje">
            <button disabled={uToku || !preuzimanje} onClick={() => stampaj('zapisnik-preuzimanje')}>Štampaj zapisnik</button>
            <label className="kvacica">
              <input type="checkbox" checked={!!preuzimanje?.potpisan} disabled={uToku || !preuzimanje || preuzimanje.potpisan}
                onChange={() => korak('potpis-zapisnika')} />
              Zapisnik je potpisan
            </label>
          </div>
        </Panel>
      </div>

      <Greska tekst={greska} />
      {otkazivanje ? (
        <UnosRazloga naziv="Razlog otkazivanja" dugme="Otkaži rezervaciju" odustani={() => postaviOtkazivanje(false)}
          potvrdi={(razlog) => korak('otkazivanje', { razlog })} />
      ) : (
        <div className="podnozje">
          <button disabled={!!uplata} onClick={() => postaviOtkazivanje(true)}>Otkaži rezervaciju</button>
          {/* Koraci 20-21 */}
          <button className="glavno" disabled={uToku || !preuzimanje?.potpisan} onClick={() => korak('primopredaja')}>Potvrdi primopredaju</button>
        </div>
      )}
    </>
  )
}

/** A3: rezervisano vozilo nije spremno, bira se zamensko po istoj ceni. */
function Zamena({ najam, zameni }: { najam: Najam; zameni: (voziloId: number) => void }) {
  const [vozila, postaviVozila] = useState<Vozilo[] | null>(null)
  const { greska, uToku, izvrsi } = useRadnja()
  return (
    <div className="zamena">
      <p>Vozilo nije spremno za izdavanje. Cena se ne menja ako kupac prihvati zamenu.</p>
      <Greska tekst={greska} />
      {!vozila ? (
        <button disabled={uToku} onClick={() => izvrsi(async () => postaviVozila(await api(`/najmovi/${najam.id}/zamenska-vozila`)))}>
          Prikaži zamenska vozila
        </button>
      ) : !vozila.length ? <p>Nema slobodnih vozila iste ili više kategorije.</p> : (
        <ul className="lista">
          {vozila.map((v) => (
            <li key={v.id}>{v.naziv}, {v.registarskaOznaka} ({v.kategorija}) <button onClick={() => zameni(v.id)}>Izaberi</button></li>
          ))}
        </ul>
      )}
    </div>
  )
}

function Zapisnik({ najam, uToku, sacuvaj }: { najam: Najam; uToku: boolean; sacuvaj: (z: unknown) => void }) {
  const p = najam.preuzimanje
  const [kilometraza, postaviKm] = useState(String(p?.kilometraza ?? najam.vozilo.kilometraza))
  const [nivo, postaviNivo] = useState(p?.nivoGoriva ?? 8)
  const [oprema, postaviOpremu] = useState(p?.opremaKompletna ?? true)
  const [napomena, postaviNapomenu] = useState(p?.napomena ?? '')
  const [ostecenja, postaviOstecenja] = useState(p?.ostecenja.map((o) => o.opis).join('\n') ?? '')
  const zakljucano = !najam.ugovor?.potpisan || !!p?.potpisan
  return (
    <form onSubmit={(e) => {
      e.preventDefault()
      sacuvaj({
        kilometraza: +kilometraza, nivoGoriva: nivo, opremaKompletna: oprema, napomena,
        ostecenja: ostecenja.split('\n').map((o) => o.trim()).filter(Boolean),
      })
    }}>
      <fieldset disabled={zakljucano}>
        <div className="polja">
          <Polje naziv={`Kilometraža (poslednja ${km(najam.vozilo.kilometraza)})`}>
            <input type="number" value={kilometraza} min={0} required onChange={(e) => postaviKm(e.target.value)} />
          </Polje>
          <Polje naziv="Nivo goriva"><IzborGoriva vrednost={nivo} promeni={postaviNivo} /></Polje>
          <Polje naziv="Postojeća oštećenja (svako u novom redu)">
            <textarea rows={2} value={ostecenja} onChange={(e) => postaviOstecenja(e.target.value)} />
          </Polje>
          <Polje naziv="Napomena">
            <textarea rows={2} value={napomena} maxLength={250} onChange={(e) => postaviNapomenu(e.target.value)} />
          </Polje>
        </div>
        <label className="kvacica">
          <input type="checkbox" checked={oprema} onChange={(e) => postaviOpremu(e.target.checked)} />
          Oprema je kompletna (rezervni točak, prva pomoć, trougao)
        </label>
        {!p?.potpisan && <button disabled={uToku || zakljucano}>{p ? 'Sačuvaj izmene zapisnika' : 'Sačuvaj zapisnik'}</button>}
      </fieldset>
    </form>
  )
}
