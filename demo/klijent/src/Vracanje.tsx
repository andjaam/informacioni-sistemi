// Slučaj upotrebe "Vraćanje vozila". Komentari navode korake iz dokumentacije.
import { useEffect, useState } from 'react'
import { api, type Nacin, type Najam, otvoriDokument } from './api'
import { evro, gorivo, Greska, IzborGoriva, IzborPlacanja, km, Oznaka, Panel, Polje, UnosRazloga, useRadnja, vreme, zaPolje } from './zajednicko'

export function Vracanje({ pocetniUgovor }: { pocetniUgovor: string }) {
  const [broj, postaviBroj] = useState(pocetniUgovor)
  const [najam, postaviNajam] = useState<Najam | null>(null)
  const { greska, uToku, izvrsi } = useRadnja()

  // Koraci 2-3
  const pronadji = () => izvrsi(async () => {
    postaviNajam(null)
    postaviNajam(await api<Najam>('/najmovi/po-ugovoru?broj=' + encodeURIComponent(broj.trim())))
  })
  useEffect(() => { if (pocetniUgovor) pronadji() }, [])

  return (
    <>
      <form className="pretraga" onSubmit={(e) => { e.preventDefault(); pronadji() }}>
        <Polje naziv="Broj ugovora">
          <input value={broj} onChange={(e) => postaviBroj(e.target.value)} required autoFocus />
        </Polje>
        <button className="glavno" disabled={uToku}>Pronađi</button>
        {najam && (
          <span className="desno">
            {najam.kupac.ime} {najam.kupac.prezime}, {najam.vozilo.naziv}, rok: {vreme(najam.kraj)} <Oznaka status={najam.status} />
          </span>
        )}
      </form>
      <Greska tekst={greska} />
      {najam && <Povratak key={najam.id} najam={najam} promeni={postaviNajam} />}
    </>
  )
}

function Povratak({ najam, promeni }: { najam: Najam; promeni: (n: Najam) => void }) {
  const { preuzimanje, vracanje, obracun } = najam
  const [vremeVracanja, postaviVreme] = useState(vracanje?.datumVreme.slice(0, 16) ?? zaPolje(new Date()))
  const [kilometraza, postaviKm] = useState(vracanje ? String(vracanje.kilometraza) : '')
  const [nivo, postaviNivo] = useState(vracanje?.nivoGoriva ?? 8)
  const [oprema, postaviOpremu] = useState(vracanje?.opremaKompletna ?? true)
  const [napomena, postaviNapomenu] = useState(vracanje?.napomena ?? '')
  const [stete, postaviStete] = useState(vracanje?.ostecenja.map((o) => ({ opis: o.opis, procena: String(o.iznosStete) })) ?? [])
  const [mehanicari, postaviMehanicare] = useState<{ id: number; ime: string }[]>([])
  const [mehanicar, postaviMehanicara] = useState('')
  const [nacin, postaviNacin] = useState<Nacin>('KARTICA')
  const [dug, postaviDug] = useState(false)
  const [izmenjeno, postaviIzmenjeno] = useState(false)
  const { greska, uToku, izvrsi } = useRadnja()

  useEffect(() => { api<{ id: number; ime: string }[]>('/mehanicari').then(postaviMehanicare, () => {}) }, [])

  if (najam.status === 'ZAVRSEN') {
    return (
      <p className="poruka uspeh">
        Najam po ugovoru {najam.ugovor?.broj} je zatvoren. Vozilo {najam.vozilo.naziv}: <Oznaka status={najam.vozilo.status} />
        {najam.nalogZaPopravku && ` Otvoren je nalog za popravku broj ${najam.nalogZaPopravku}.`}
      </p>
    )
  }

  const korak = (putanja: string, telo: unknown = {}) =>
    izvrsi(async () => promeni(await api<Najam>(`/najmovi/${najam.id}/vracanje/${putanja}`, telo)))
  const stampaj = (vrsta: string) => izvrsi(() => otvoriDokument(najam.id, vrsta))
  const reseno = obracun?.ishod === 'NAPLACEN' || obracun?.ishod === 'DUG'
  const zakljucano = reseno || !!vracanje?.potpisan
  // Posle izmene unosa stari obračun više ne važi, pa se čeka novi.
  const vazi = !!obracun && !izmenjeno
  const izmeni = <T,>(postavi: (v: T) => void) => (v: T) => { postavi(v); postaviIzmenjeno(true) }
  const promeniStete = izmeni(postaviStete)

  return (
    <>
      <div className="mreza">
        {/* Koraci 4-7 */}
        <Panel naslov="Stanje vozila" gotovo={zakljucano}>
          <form onSubmit={(e) => {
            e.preventDefault()
            izvrsi(async () => {
              promeni(await api<Najam>(`/najmovi/${najam.id}/vracanje/zapisnik`, {
                vreme: vremeVracanja, kilometraza: +kilometraza, nivoGoriva: nivo, opremaKompletna: oprema, napomena,
                novaOstecenja: stete.map((s) => ({ opis: s.opis.trim(), procena: +s.procena })),
                mehanicarId: stete.length ? +mehanicar : null,
              }))
              postaviIzmenjeno(false)
            })
          }}>
            <fieldset disabled={zakljucano}>
              <div className="tabela">
                <table>
                  <thead><tr><th></th><th>Preuzimanje</th><th>Vraćanje</th></tr></thead>
                  <tbody>
                    <tr>
                      <th>Vreme</th><td>{preuzimanje && vreme(preuzimanje.datumVreme)}</td>
                      <td><input aria-label="Vreme vraćanja" type="datetime-local" required value={vremeVracanja} onChange={(e) => izmeni(postaviVreme)(e.target.value)} /></td>
                    </tr>
                    <tr>
                      <th>Kilometraža</th><td>{preuzimanje && km(preuzimanje.kilometraza)}</td>
                      <td><input aria-label="Kilometraža pri vraćanju" type="number" min={0} required value={kilometraza} onChange={(e) => izmeni(postaviKm)(e.target.value)} /></td>
                    </tr>
                    <tr>
                      <th>Nivo goriva</th><td>{preuzimanje && gorivo(preuzimanje.nivoGoriva)}</td>
                      <td><IzborGoriva vrednost={nivo} promeni={izmeni(postaviNivo)} /></td>
                    </tr>
                    <tr>
                      <th>Oprema</th><td>{preuzimanje?.opremaKompletna ? 'Kompletna' : 'Nije kompletna'}</td>
                      <td>
                        <label className="kvacica">
                          <input type="checkbox" checked={oprema} onChange={(e) => izmeni(postaviOpremu)(e.target.checked)} /> Kompletna
                        </label>
                      </td>
                    </tr>
                    <tr>
                      <th>Ranija oštećenja</th>
                      <td colSpan={2}>{preuzimanje?.ostecenja.map((o) => o.opis).join(', ') || 'Nema'}</td>
                    </tr>
                  </tbody>
                </table>
              </div>

              {/* A2: novo oštećenje procenjuje mehaničar */}
              <h3>Nova oštećenja</h3>
              {stete.map((s, i) => (
                <div className="steta" key={i}>
                  <input aria-label="Opis oštećenja" placeholder="Opis" required maxLength={250} value={s.opis}
                    onChange={(e) => promeniStete(stete.map((x, j) => (j === i ? { ...x, opis: e.target.value } : x)))} />
                  <input aria-label="Procena štete u evrima" placeholder="Procena (€)" type="number" min={0} step="0.01" required value={s.procena}
                    onChange={(e) => promeniStete(stete.map((x, j) => (j === i ? { ...x, procena: e.target.value } : x)))} />
                  <button type="button" onClick={() => promeniStete(stete.filter((_, j) => j !== i))}>Ukloni</button>
                </div>
              ))}
              {!!stete.length && (
                <Polje naziv="Štetu je procenio mehaničar">
                  <select required value={mehanicar} onChange={(e) => izmeni(postaviMehanicara)(e.target.value)}>
                    <option value="">Izaberite</option>
                    {mehanicari.map((m) => <option key={m.id} value={m.id}>{m.ime}</option>)}
                  </select>
                </Polje>
              )}
              <Polje naziv="Napomena">
                <input value={napomena} maxLength={250} onChange={(e) => izmeni(postaviNapomenu)(e.target.value)} />
              </Polje>
              {!zakljucano && (
                <div className="radnje">
                  <button type="button" onClick={() => promeniStete([...stete, { opis: '', procena: '' }])}>Dodaj oštećenje</button>
                  <button className={vazi ? '' : 'glavno'} disabled={uToku}>Sačuvaj i obračunaj</button>
                </div>
              )}
            </fieldset>
          </form>
        </Panel>

        {/* Koraci 8-11 */}
        <Panel naslov="Obračun dodatnih troškova" gotovo={vazi && obracun.ishod !== 'NEIZMIREN'}>
          {!vazi ? <p>Unesite stanje vozila i izaberite „Sačuvaj i obračunaj“.</p> : (
            <>
              <div className="tabela">
                <table>
                  <thead><tr><th>Stavka</th><th>Iznos</th></tr></thead>
                  <tbody>
                    <tr><td>Kašnjenje ({obracun.minutaKasnjenja} min)</td><td>{evro(obracun.penal)}</td></tr>
                    <tr><td>Dopuna goriva</td><td>{evro(obracun.gorivo)}</td></tr>
                    <tr><td>Prekoračena kilometraža ({km(obracun.prekoraceniKilometri)})</td><td>{evro(obracun.kilometraza)}</td></tr>
                    <tr><td>Šteta (procena mehaničara)</td><td>{evro(obracun.steta)}</td></tr>
                  </tbody>
                  <tfoot><tr><th>Ukupno</th><th>{evro(obracun.ukupno)}</th></tr></tfoot>
                </table>
              </div>
              {obracun.ishod === 'BEZ_TROSKOVA' && <p>Nema dodatnih troškova. Odštampajte zapisnik za potpis.</p>}
              {obracun.ishod === 'NAPLACEN' && <p>Troškovi su naplaćeni.</p>}
              {obracun.ishod === 'DUG' && <p>Iznos je evidentiran kao dug. Kupac ne može da napravi novu rezervaciju dok ga ne izmiri.</p>}
              {obracun.ishod === 'NEIZMIREN' && (dug ? (
                <UnosRazloga naziv="Zašto troškovi nisu naplaćeni" dugme="Evidentiraj dug" odustani={() => postaviDug(false)}
                  potvrdi={(razlog) => korak('dug', { razlog })} />
              ) : (
                <>
                  <IzborPlacanja vrednost={nacin} promeni={postaviNacin} />
                  <div className="radnje">
                    <button onClick={() => postaviDug(true)}>Evidentiraj dug</button>
                    <button className="glavno" disabled={uToku} onClick={() => korak('uplata', { nacin })}>Evidentiraj uplatu</button>
                  </div>
                </>
              ))}
            </>
          )}
        </Panel>
      </div>

      <Greska tekst={greska} />
      {/* Koraci 12-14 */}
      <div className="podnozje">
        <div className="radnje">
          <button disabled={uToku || !vazi || obracun.ishod === 'NEIZMIREN'} onClick={() => stampaj('zapisnik-vracanje')}>Štampaj zapisnik</button>
          {obracun?.ishod === 'NAPLACEN' && <button disabled={uToku} onClick={() => stampaj('racun-troskovi')}>Štampaj račun</button>}
          <label className="kvacica">
            <input type="checkbox" checked={!!vracanje?.potpisan} onChange={() => korak('potpis')}
              disabled={uToku || !vazi || obracun.ishod === 'NEIZMIREN' || vracanje?.potpisan} />
            Zapisnik je potpisan
          </label>
        </div>
        <button className="glavno" disabled={uToku || !vracanje?.potpisan} onClick={() => korak('zatvaranje')}>Zatvori najam</button>
      </div>
    </>
  )
}
