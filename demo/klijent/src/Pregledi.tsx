// Pregled stanja: najmovi, vozila i nalozi za popravku.
import { useEffect, useState } from 'react'
import { api, type Najam, type Vozilo } from './api'
import { evro, Greska, km, Oznaka, Panel, useRadnja, vreme } from './zajednicko'

interface Nalog { id: number; vozilo: string; opis: string; procena: number; mehanicar: string; status: string }

export function Pregledi({ vrati }: { vrati: (ugovor: string) => void }) {
  const [podaci, postavi] = useState<[Najam[], Vozilo[], Nalog[]] | null>(null)
  const { greska, izvrsi } = useRadnja()
  useEffect(() => {
    izvrsi(async () => postavi(await Promise.all([api<Najam[]>('/najmovi'), api<Vozilo[]>('/vozila'), api<Nalog[]>('/nalozi')])))
  }, [])
  if (!podaci) return <Greska tekst={greska} />
  const [najmovi, vozila, nalozi] = podaci
  return (
    <>
      <Panel naslov="Najmovi">
        <div className="tabela">
          <table>
            <thead><tr><th>Ugovor</th><th>Kupac</th><th>Vozačka dozvola</th><th>Vozilo</th><th>Period</th><th>Cena</th><th>Status</th><th></th></tr></thead>
            <tbody>
              {najmovi.map((n) => (
                <tr key={n.id}>
                  <td>{n.ugovor?.broj ?? '–'}</td>
                  <td>{n.kupac.ime} {n.kupac.prezime}{n.kupac.dug > 0 && ` (dug ${evro(n.kupac.dug)})`}</td>
                  <td>{n.kupac.brojVozackeDozvole}</td>
                  <td>{n.vozilo.naziv}</td>
                  <td>{vreme(n.pocetak)} – {vreme(n.kraj)}</td>
                  <td>{evro(n.ukupnaCena)}</td>
                  <td><Oznaka status={n.status} /></td>
                  <td>{(n.status === 'AKTIVAN' || n.status === 'KASNI') && n.ugovor && <button onClick={() => vrati(n.ugovor!.broj)}>Vrati vozilo</button>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Panel>
      <Panel naslov="Vozila">
        <div className="tabela">
          <table>
            <thead><tr><th>Oznaka</th><th>Vozilo</th><th>Kategorija</th><th>Cena po danu</th><th>Kilometraža</th><th>Status</th></tr></thead>
            <tbody>
              {vozila.map((v) => (
                <tr key={v.id}>
                  <td>{v.registarskaOznaka}</td><td>{v.naziv} ({v.godiste})</td><td>{v.kategorija}</td>
                  <td>{evro(v.cenaPoDanu)}</td><td>{km(v.kilometraza)}</td><td><Oznaka status={v.status} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Panel>
      <Panel naslov="Nalozi za popravku">
        {!nalozi.length ? <p>Nema otvorenih naloga.</p> : (
          <div className="tabela">
            <table>
              <thead><tr><th>Broj</th><th>Vozilo</th><th>Opis</th><th>Procena</th><th>Mehaničar</th><th>Status</th></tr></thead>
              <tbody>
                {nalozi.map((n) => (
                  <tr key={n.id}>
                    <td>{n.id}</td><td>{n.vozilo}</td><td>{n.opis}</td><td>{evro(n.procena)}</td><td>{n.mehanicar}</td>
                    <td><Oznaka status={n.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Panel>
    </>
  )
}
