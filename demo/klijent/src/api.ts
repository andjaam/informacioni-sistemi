// Tipovi podataka i pozivi ka serveru.

export type Status = 'REZERVISANO' | 'AKTIVAN' | 'KASNI' | 'ZAVRSEN' | 'OTKAZANO'
export type StatusVozila = 'DOSTUPNO' | 'IZNAJMLJENO' | 'NEISPRAVNO' | 'DEAKTIVIRANO'
export type Nacin = 'KARTICA' | 'GOTOVINA'

export interface Kupac {
  id: number
  ime: string
  prezime: string
  telefon: string
  email: string
  brojVozackeDozvole: string
  vozackaVaziDo: string | null
  dug: number
}

export interface Vozilo {
  id: number
  registarskaOznaka: string
  naziv: string
  godiste: number
  kategorija: string
  cenaPoDanu: number
  kilometraza: number
  status: StatusVozila
}

export interface Pregled {
  datumVreme: string
  kilometraza: number
  nivoGoriva: number
  opremaKompletna: boolean
  napomena: string | null
  potpisan: boolean
  ostecenja: { opis: string; iznosStete: number }[]
}

export interface Obracun {
  minutaKasnjenja: number
  penal: number
  gorivo: number
  prekoraceniKilometri: number
  kilometraza: number
  steta: number
  ukupno: number
  ishod: 'NEIZMIREN' | 'BEZ_TROSKOVA' | 'NAPLACEN' | 'DUG'
}

export interface Najam {
  id: number
  status: Status
  kupac: Kupac
  vozilo: Vozilo
  pocetak: string
  kraj: string
  stvarnoVracanje: string | null
  brojDana: number
  cenaPoDanu: number
  ukupnaCena: number
  razlogOtkazivanja: string | null
  ugovor: { broj: string; dozvoljenaKilometraza: number; cenaPoKilometru: number; potpisan: boolean } | null
  uplata: Nacin | null
  preuzimanje: Pregled | null
  vracanje: Pregled | null
  obracun: Obracun | null
  nalogZaPopravku: number | null
}

export interface Ponuda {
  vozilo: Vozilo
  brojDana: number
  ukupno: number
}

export interface Korisnik {
  token: string
  ime: string
  uloga: string
}

let token = ''
let naIsteklu = () => {}

export function podesiSesiju(t: string, istekla: () => void) {
  token = t
  naIsteklu = istekla
}

async function posalji(putanja: string, telo?: unknown): Promise<Response> {
  let r: Response
  try {
    r = await fetch('/api' + putanja, {
      method: telo === undefined ? 'GET' : 'POST',
      headers: {
        ...(token && { Authorization: 'Bearer ' + token }),
        ...(telo !== undefined && { 'Content-Type': 'application/json' }),
      },
      body: telo === undefined ? undefined : JSON.stringify(telo),
    })
  } catch {
    throw new Error('Server nije dostupan. Proverite da li je pokrenut.')
  }
  if (r.ok) return r
  if (r.status === 401 && token) naIsteklu()
  const odgovor = await r.json().catch(() => null)
  throw new Error(odgovor?.poruka ?? (r.status === 403 ? 'Nemate pravo na ovu radnju.' : 'Došlo je do greške. Pokušajte ponovo.'))
}

export async function api<T>(putanja: string, telo?: unknown): Promise<T> {
  return (await posalji(putanja, telo)).json()
}

/** Otvara PDF u novoj kartici, odakle se štampa. */
export async function otvoriDokument(id: number, vrsta: string) {
  const kartica = window.open('', '_blank')
  try {
    const url = URL.createObjectURL(await (await posalji(`/najmovi/${id}/dokumenti/${vrsta}`)).blob())
    if (kartica) {
      kartica.location.href = url
    } else {
      // Pregledač je blokirao novu karticu, pa se dokument preuzima.
      const a = document.createElement('a')
      a.href = url
      a.download = vrsta + '.pdf'
      a.click()
    }
  } catch (e) {
    kartica?.close()
    throw e
  }
}
