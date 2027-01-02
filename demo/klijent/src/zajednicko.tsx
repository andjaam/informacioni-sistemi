// Sitni delovi koje koristi više ekrana.
import { type ReactNode, useState } from 'react'
import type { Nacin } from './api'

export const evro = (n: number) => n.toLocaleString('de-DE', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + ' €'
export const km = (n: number) => n.toLocaleString('de-DE') + ' km'
export const datum = (s: string) => `${s.slice(8, 10)}.${s.slice(5, 7)}.${s.slice(0, 4)}.`
export const vreme = (s: string) => `${datum(s)} ${s.slice(11, 16)}`

/** Lokalno vreme u obliku koji traži polje datetime-local. */
export function zaPolje(d: Date) {
  return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16)
}

const GORIVO = ['Prazan', '1/8', '1/4', '3/8', '1/2', '5/8', '3/4', '7/8', 'Pun']
export const gorivo = (n: number) => GORIVO[n]

const NAZIVI: Record<string, string> = {
  REZERVISANO: 'Rezervisano',
  AKTIVAN: 'Aktivan',
  KASNI: 'Kasni',
  ZAVRSEN: 'Završen',
  OTKAZANO: 'Otkazano',
  DOSTUPNO: 'Dostupno',
  IZNAJMLJENO: 'Iznajmljeno',
  NEISPRAVNO: 'Neispravno',
  DEAKTIVIRANO: 'Deaktivirano',
  OTVOREN: 'Otvoren',
}

export const Oznaka = ({ status }: { status: string }) => <span className={'oznaka ' + status}>{NAZIVI[status] ?? status}</span>

/** Izvršava radnju, sprečava dupli klik i pamti poruku o grešci. */
export function useRadnja() {
  const [greska, postaviGresku] = useState('')
  const [uToku, postaviUToku] = useState(false)
  async function izvrsi(radnja: () => Promise<unknown>) {
    if (uToku) return
    postaviGresku('')
    postaviUToku(true)
    try {
      await radnja()
    } catch (e) {
      postaviGresku((e as Error).message)
    } finally {
      postaviUToku(false)
    }
  }
  return { greska, uToku, izvrsi }
}

export const Greska = ({ tekst }: { tekst: string }) => (tekst ? <p className="greska" role="alert">{tekst}</p> : null)

export function Panel({ naslov, gotovo, children }: { naslov: string; gotovo?: boolean; children: ReactNode }) {
  return (
    <section className="panel">
      <h2>
        {naslov} {gotovo && <span className="gotovo">✓ Završeno</span>}
      </h2>
      {children}
    </section>
  )
}

export function Polje({ naziv, children }: { naziv: string; children: ReactNode }) {
  return (
    <label className="polje">
      <span>{naziv}</span>
      {children}
    </label>
  )
}

export function IzborGoriva({ vrednost, promeni, disabled }: { vrednost: number; promeni: (n: number) => void; disabled?: boolean }) {
  return (
    <select value={vrednost} disabled={disabled} onChange={(e) => promeni(+e.target.value)}>
      {GORIVO.map((g, i) => <option key={g} value={i}>{g}</option>).reverse()}
    </select>
  )
}

export function IzborPlacanja({ vrednost, promeni, disabled }: { vrednost: Nacin; promeni: (n: Nacin) => void; disabled?: boolean }) {
  return (
    <fieldset className="placanje" disabled={disabled}>
      <legend>Način plaćanja</legend>
      {(['KARTICA', 'GOTOVINA'] as const).map((n) => (
        <label key={n}>
          <input type="radio" name="placanje" checked={vrednost === n} onChange={() => promeni(n)} />
          {n === 'KARTICA' ? 'Kartica' : 'Gotovina'}
        </label>
      ))}
    </fieldset>
  )
}

/** Red sa poljem i dugmetom za unos razloga (otkazivanje, dug). */
export function UnosRazloga({ naziv, dugme, potvrdi, odustani }: {
  naziv: string
  dugme: string
  potvrdi: (razlog: string) => void
  odustani: () => void
}) {
  const [razlog, postavi] = useState('')
  return (
    <form className="razlog" onSubmit={(e) => { e.preventDefault(); potvrdi(razlog.trim()) }}>
      <Polje naziv={naziv}>
        <input value={razlog} onChange={(e) => postavi(e.target.value)} maxLength={250} autoFocus />
      </Polje>
      <button className="glavno" disabled={!razlog.trim()}>{dugme}</button>
      <button type="button" onClick={odustani}>Odustani</button>
    </form>
  )
}
