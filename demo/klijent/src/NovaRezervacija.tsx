// Podtok S2: rezervacija na šalteru za kupca koji nema rezervaciju.
import { type FormEvent, useEffect, useState } from 'react'
import { api, type Kupac, type Najam, type Ponuda } from './api'
import { evro, Greska, Panel, Polje, useRadnja, zaPolje } from './zajednicko'

const PRAZAN = { ime: '', prezime: '', datumRodjenja: '', telefon: '', email: '', brojVozackeDozvole: '' }

export function NovaRezervacija({ kupac, vozacka, uspeh, odustani }: {
  kupac: Kupac | null
  vozacka: string
  uspeh: (n: Najam) => void
  odustani: () => void
}) {
  const [od, postaviOd] = useState(() => zaPolje(new Date()))
  const [doVremena, postaviDo] = useState(() => zaPolje(new Date(Date.now() + 2 * 86400000)))
  const [kategorije, postaviKategorije] = useState<string[]>([])
  const [filter, postaviFilter] = useState({ kategorija: '', marka: '', maksimalnaCena: '' })
  const [ponude, postaviPonude] = useState<Ponuda[] | null>(null)
  const [izbor, postaviIzbor] = useState<number | null>(null)
  const [novi, postaviNovog] = useState({ ...PRAZAN, brojVozackeDozvole: vozacka })
  const { greska, uToku, izvrsi } = useRadnja()

  useEffect(() => { api<string[]>('/kategorije').then(postaviKategorije, () => {}) }, [])

  const ponistiPonudu = () => { postaviPonude(null); postaviIzbor(null) }
  const trazi = (e: FormEvent) => {
    e.preventDefault()
    izvrsi(async () => {
      postaviIzbor(null)
      postaviPonude(await api('/ponuda?' + new URLSearchParams({ pocetak: od, kraj: doVremena, ...filter })))
    })
  }
  const rezervisi = (e: FormEvent) => {
    e.preventDefault()
    izvrsi(async () => uspeh(await api<Najam>('/rezervacije', {
      kupacId: kupac?.id ?? null, noviKupac: kupac ? null : novi, voziloId: izbor, pocetak: od, kraj: doVremena,
    })))
  }
  const polje = (naziv: string, kljuc: keyof typeof PRAZAN, type = 'text') => (
    <Polje naziv={naziv}>
      <input type={type} value={novi[kljuc]} required onChange={(e) => postaviNovog({ ...novi, [kljuc]: e.target.value })} />
    </Polje>
  )

  return (
    <Panel naslov={'Nova rezervacija na šalteru' + (kupac ? ` – ${kupac.ime} ${kupac.prezime}` : '')}>
      <form onSubmit={trazi}>
        <div className="polja cetiri">
          <Polje naziv="Preuzimanje"><input type="datetime-local" value={od} required onChange={(e) => { postaviOd(e.target.value); ponistiPonudu() }} /></Polje>
          <Polje naziv="Vraćanje"><input type="datetime-local" value={doVremena} required onChange={(e) => { postaviDo(e.target.value); ponistiPonudu() }} /></Polje>
          <Polje naziv="Kategorija">
            <select value={filter.kategorija} onChange={(e) => postaviFilter({ ...filter, kategorija: e.target.value })}>
              <option value="">Sve</option>
              {kategorije.map((k) => <option key={k}>{k}</option>)}
            </select>
          </Polje>
          <Polje naziv="Marka"><input value={filter.marka} onChange={(e) => postaviFilter({ ...filter, marka: e.target.value })} /></Polje>
          <Polje naziv="Najviša cena po danu (€)">
            <input type="number" min={0} value={filter.maksimalnaCena} onChange={(e) => postaviFilter({ ...filter, maksimalnaCena: e.target.value })} />
          </Polje>
        </div>
        <div className="radnje">
          <button className="glavno" disabled={uToku}>Prikaži dostupna vozila</button>
          <button type="button" onClick={odustani}>Odustani</button>
        </div>
      </form>

      {ponude && !ponude.length && <p className="poruka">Nema dostupnih vozila. Promenite period ili filtere.</p>}
      {!!ponude?.length && (
        <form onSubmit={rezervisi}>
          <div className="tabela">
            <table>
              <thead><tr><th></th><th>Vozilo</th><th>Kategorija</th><th>Cena po danu</th><th>Ukupno</th></tr></thead>
              <tbody>
                {ponude.map(({ vozilo: v, brojDana, ukupno }) => (
                  <tr key={v.id} className="birljiv" onClick={() => postaviIzbor(v.id)}>
                    <td><input type="radio" name="vozilo" aria-label={v.naziv} checked={izbor === v.id} onChange={() => postaviIzbor(v.id)} /></td>
                    <td>{v.naziv} ({v.godiste}), {v.registarskaOznaka}</td>
                    <td>{v.kategorija}</td>
                    <td>{evro(v.cenaPoDanu)}</td>
                    <td>{evro(ukupno)} ({brojDana} {brojDana % 10 === 1 && brojDana % 100 !== 11 ? 'dan' : 'dana'})</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {!kupac && (
            <>
              <h3>Novi kupac</h3>
              <div className="polja cetiri">
                {polje('Ime', 'ime')}
                {polje('Prezime', 'prezime')}
                {polje('Datum rođenja', 'datumRodjenja', 'date')}
                {polje('Telefon', 'telefon', 'tel')}
                {polje('Adresa elektronske pošte', 'email', 'email')}
                {polje('Broj vozačke dozvole', 'brojVozackeDozvole')}
              </div>
            </>
          )}
          <button className="glavno" disabled={uToku || !izbor}>Potvrdi rezervaciju</button>
        </form>
      )}
      <Greska tekst={greska} />
    </Panel>
  )
}
