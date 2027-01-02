import { useEffect, useState } from 'react'
import { api, type Korisnik, podesiSesiju } from './api'
import { Izdavanje } from './Izdavanje'
import { Pregledi } from './Pregledi'
import { Vracanje } from './Vracanje'
import { Greska, Polje, useRadnja } from './zajednicko'

const EKRANI = ['Izdavanje', 'Vraćanje', 'Pregled'] as const
type Ekran = (typeof EKRANI)[number]

export function App() {
  const [korisnik, postaviKorisnika] = useState<Korisnik | null>(null)
  const [ekran, postaviEkran] = useState<Ekran>('Izdavanje')
  const [ugovor, postaviUgovor] = useState('')

  if (!korisnik) return <Prijava uspeh={(k) => {
    podesiSesiju(k.token, () => postaviKorisnika(null))
    postaviKorisnika(k)
  }} />

  const odjava = () => {
    podesiSesiju('', () => {})
    postaviKorisnika(null)
  }
  const vrati = (broj: string) => {
    postaviUgovor(broj)
    postaviEkran('Vraćanje')
  }

  return (
    <>
      <header>
        <strong>RENT-A-CAR</strong>
        <nav>
          {EKRANI.map((e) => (
            <button key={e} aria-current={e === ekran ? 'page' : undefined} onClick={() => { postaviUgovor(''); postaviEkran(e) }}>
              {e}
            </button>
          ))}
        </nav>
        <span>Zaposleni: {korisnik.ime}</span>
        <button onClick={odjava}>Odjava</button>
      </header>
      <main>
        {korisnik.uloga !== 'ZAPOSLENI' ? <p>Prototip sadrži samo ekrane za zaposlene na šalteru.</p>
          : ekran === 'Izdavanje' ? <Izdavanje />
          : ekran === 'Vraćanje' ? <Vracanje key={ugovor} pocetniUgovor={ugovor} />
          : <Pregledi vrati={vrati} />}
      </main>
    </>
  )
}

function Prijava({ uspeh }: { uspeh: (k: Korisnik) => void }) {
  const [email, postaviEmail] = useState('')
  const [lozinka, postaviLozinku] = useState('')
  const { greska, uToku, izvrsi } = useRadnja()
  useEffect(() => podesiSesiju('', () => {}), [])
  return (
    <form className="prijava panel" onSubmit={(e) => {
      e.preventDefault()
      izvrsi(async () => uspeh(await api<Korisnik>('/prijava', { email, lozinka })))
    }}>
      <h1>RENT-A-CAR</h1>
      <p>Prijava za zaposlene</p>
      <Polje naziv="Adresa elektronske pošte">
        <input type="email" value={email} onChange={(e) => postaviEmail(e.target.value)} required autoFocus autoComplete="username" />
      </Polje>
      <Polje naziv="Lozinka">
        <input type="password" value={lozinka} onChange={(e) => postaviLozinku(e.target.value)} required autoComplete="current-password" />
      </Polje>
      <Greska tekst={greska} />
      <button className="glavno" disabled={uToku}>Prijavi se</button>
    </form>
  )
}
