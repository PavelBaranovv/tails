export type Species = "CAT" | "DOG" | "PARROT" | "OTHER"
export type Sex = "MALE" | "FEMALE"

export type AnimalCard = {
  id: number
  name: string
  species: Species
  sex: Sex | null
  birthMonth: number | null
  birthYear: number | null
  district: string
  photoUrl: string
  photoUrls: string[]
  otherSpecies: string | null
  breed: string | null
  description: string | null
  shelterName: string
  phone: string
  address: string
}

export type AnimalFilters = {
  district: string
  species: Species | ""
  minAge: number | null
  maxAge: number | null
}

export const DISTRICTS = [
  "Адмиралтейский",
  "Василеостровский",
  "Выборгский",
  "Калининский",
  "Кировский",
  "Колпинский",
  "Красногвардейский",
  "Красносельский",
  "Кронштадтский",
  "Курортный",
  "Московский",
  "Невский",
  "Петроградский",
  "Петродворцовый",
  "Приморский",
  "Пушкинский",
  "Фрунзенский",
  "Центральный",
]

export const SPECIES: { value: Species; label: string }[] = [
  { value: "CAT", label: "Кошка" },
  { value: "DOG", label: "Собака" },
  { value: "PARROT", label: "Попугай" },
  { value: "OTHER", label: "Другое" },
]

export const AGE_OPTIONS: { label: string; minAge: number | null; maxAge: number | null }[] = [
  { label: "Любой", minAge: null, maxAge: null },
  { label: "До года", minAge: null, maxAge: 11 },
  { label: "От 1 до 3 лет", minAge: 12, maxAge: 35 },
  { label: "Старше 3 лет", minAge: 36, maxAge: null },
]


export function speciesLabel(species: Species, sex?: Sex | null) {
  if (species === "CAT" && sex === "MALE") {
    return "Кот"
  }
  if (species === "CAT" && sex === "FEMALE") {
    return "Кошка"
  }
  return SPECIES.find((item) => item.value === species)?.label ?? species
}

export function sexLabel(sex: Sex) {
  return sex === "MALE" ? "Мальчик" : "Девочка"
}

export function ageInMonths(animal: AnimalCard, today = new Date()) {
  if (animal.birthYear == null || animal.birthMonth == null) {
    return null
  }
  const months =
    (today.getFullYear() - animal.birthYear) * 12 +
    (today.getMonth() + 1 - animal.birthMonth)
  return Math.max(months, 0)
}

export function formatAge(months: number) {
  const years = Math.floor(months / 12)
  const rest = months % 12
  if (years === 0) {
    return `${rest} мес.`
  }
  const mod10 = years % 10
  const mod100 = years % 100
  const yearWord =
    mod10 === 1 && mod100 !== 11
      ? "год"
      : mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)
        ? "года"
        : "лет"
  if (rest === 0) {
    return `${years} ${yearWord}`
  }
  return `${years} ${yearWord} ${rest} мес.`
}

type AnimalSummary = {
  id: number
  name: string
  species: Species
  otherSpecies?: string | null
  gender?: Sex | null
  birthMonth?: number | null
  birthYear?: number | null
  shelterName?: string | null
  district?: string | null
  photoUrl?: string | null
}

type AnimalDetails = AnimalSummary & {
  breed?: string | null
  description?: string | null
  photos?: { url?: string | null }[] | null
  shelter?: {
    name?: string | null
    phone?: string | null
    district?: string | null
    address?: string | null
  } | null
}

type AnimalPageResponse = {
  content: AnimalSummary[]
}

export async function getAnimals(filters: AnimalFilters) {
  const params = new URLSearchParams({ status: "AVAILABLE", page: "1", size: "100" })
  if (filters.district) {
    params.set("district", filters.district)
  }
  if (filters.species) {
    params.set("species", filters.species)
  }
  if (filters.minAge != null) {
    params.set("minAge", String(filters.minAge))
  }
  if (filters.maxAge != null) {
    params.set("maxAge", String(filters.maxAge))
  }

  const response = await fetch(`/api/v1/animals?${params}`)
  if (!response.ok) {
    throw new Error("Не удалось загрузить питомцев.")
  }
  const page = (await response.json()) as AnimalPageResponse
  return page.content.map(toCard)
}

export async function getAnimal(id: number) {
  const response = await fetch(`/api/v1/animals/${id}`)
  if (response.status === 404) {
    return null
  }
  if (!response.ok) {
    throw new Error("Не удалось загрузить питомца.")
  }
  return toCard((await response.json()) as AnimalDetails)
}

function toCard(animal: AnimalDetails): AnimalCard {
  const photoUrls = (animal.photos ?? [])
    .map((photo) => photo.url)
    .filter((url): url is string => Boolean(url))
  if (photoUrls.length === 0 && animal.photoUrl) {
    photoUrls.push(animal.photoUrl)
  }

  return {
    id: animal.id,
    name: animal.name,
    species: animal.species,
    sex: animal.gender ?? null,
    birthMonth: animal.birthMonth ?? null,
    birthYear: animal.birthYear ?? null,
    district: animal.shelter?.district ?? animal.district ?? "",
    photoUrl: photoUrls[0] ?? "",
    photoUrls,
    otherSpecies: animal.otherSpecies ?? null,
    breed: animal.breed ?? null,
    description: animal.description ?? null,
    shelterName: animal.shelter?.name ?? animal.shelterName ?? "",
    phone: animal.shelter?.phone ?? "",
    address: animal.shelter?.address ?? "",
  }
}
