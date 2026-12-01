import { authHeaders, getShelterId } from "./auth"
import { sexLabel, speciesLabel, SPECIES, type Sex, type Species } from "./animals"

export type PetStatus = "HIDDEN" | "AVAILABLE" | "ADOPTED"

export type ShelterPet = {
  id: number
  photoUrls: string[]
  species: Species
  speciesOther: string | null
  name: string
  birthMonth: number | null
  birthYear: number | null
  sex: Sex | null
  breed: string | null
  description: string
  status: PetStatus
}

export type PetInput = Omit<ShelterPet, "id">

export type ShelterPetView = ShelterPet & { age: string }

export const PET_STATUSES: { value: PetStatus; label: string }[] = [
  { value: "AVAILABLE", label: "Доступен" },
  { value: "HIDDEN", label: "Скрыт" },
  { value: "ADOPTED", label: "Приютили" },
]

export const MONTHS = [
  "Январь",
  "Февраль",
  "Март",
  "Апрель",
  "Май",
  "Июнь",
  "Июль",
  "Август",
  "Сентябрь",
  "Октябрь",
  "Ноябрь",
  "Декабрь",
]

export function petStatusLabel(status: PetStatus, sex: Sex | null) {
  if (status === "AVAILABLE" && sex === "FEMALE") {
    return "Доступна"
  }
  return PET_STATUSES.find((item) => item.value === status)?.label ?? status
}

export function petSpeciesLabel(pet: Pick<ShelterPet, "species" | "speciesOther" | "sex">) {
  if (pet.species === "OTHER" && pet.speciesOther) {
    return pet.speciesOther
  }
  return speciesLabel(pet.species, pet.sex)
}

export function petSexLabel(sex: Sex | null) {
  return sex == null ? "Пол неизвестен" : sexLabel(sex)
}

export function petBreedLabel(breed: string | null) {
  return breed == null ? "Порода неизвестна" : breed
}

function word(count: number, one: string, few: string, many: string) {
  const lastTwo = count % 100
  if (lastTwo >= 11 && lastTwo <= 14) {
    return many
  }
  switch (count % 10) {
    case 1:
      return one
    case 2:
    case 3:
    case 4:
      return few
    default:
      return many
  }
}

export function formatPetAge(birthMonth: number | null, birthYear: number | null) {
  if (birthYear == null) {
    return "Возраст неизвестен"
  }

  const now = new Date()
  const currentYear = now.getFullYear()
  const currentMonth = now.getMonth() + 1
  if (birthMonth == null) {
    const years = currentYear - birthYear
    return years < 0 ? "Возраст неизвестен" : `${years} ${word(years, "год", "года", "лет")}`
  }

  const totalMonths = (currentYear - birthYear) * 12 + (currentMonth - birthMonth)
  if (totalMonths < 0) {
    return "Возраст неизвестен"
  }
  const years = Math.floor(totalMonths / 12)
  const months = totalMonths % 12
  if (years === 0) {
    return `${months} ${word(months, "месяц", "месяца", "месяцев")}`
  }
  if (months === 0) {
    return `${years} ${word(years, "год", "года", "лет")}`
  }
  return `${years} ${word(years, "год", "года", "лет")} ${months} ${word(months, "месяц", "месяца", "месяцев")}`
}

type ShelterPetJson = {
  id?: number
  photoKey?: string | null
  species?: Species
  speciesOther?: string | null
  name?: string
  age?: string
  birthMonth?: number | null
  birthYear?: number | null
  gender?: Sex | null
  breed?: string | null
  status?: PetStatus
}

type AnimalDetailsJson = {
  id?: number
  name?: string
  species?: Species
  otherSpecies?: string | null
  gender?: Sex | null
  birthMonth?: number | null
  birthYear?: number | null
  breed?: string | null
  description?: string | null
  status?: PetStatus
  photos?: { url?: string | null }[] | null
}

const PHOTO_PUBLIC_PREFIX = "http://localhost:9000/animal-photos/"

const STATUSES: PetStatus[] = ["AVAILABLE", "HIDDEN", "ADOPTED"]

export async function listShelterPets(status: PetStatus | "ALL", species: Species | "") {
  const selected = status === "ALL" ? STATUSES : [status]
  const groups = await Promise.all(selected.map((item) => fetchPets(item, species)))
  return groups.flat()
}

export async function getPet(id: number) {
  const response = await request(`/api/v1/animals/${id}`, "GET")
  if (response.status === 404) {
    return null
  }
  if (!response.ok) {
    throw await apiError(response, "Не удалось загрузить питомца.")
  }
  return fromDetails((await response.json()) as AnimalDetailsJson)
}

export async function createPet(input: PetInput) {
  const shelterId = getShelterId()
  if (shelterId == null) {
    throw new Error("Сессия истекла. Войдите снова.")
  }
  const response = await request(`/api/v1/animals?shelterId=${shelterId}`, "POST", toRequest(input))
  if (!response.ok) {
    throw await apiError(response, "Не удалось сохранить питомца.")
  }
  const created = (await response.json()) as { id?: number }
  if (created.id == null) {
    throw new Error("Не удалось сохранить питомца.")
  }
  return created.id
}

export async function uploadPetPhotos(id: number, files: File[]) {
  for (const file of files) {
    const body = new FormData()
    body.append("file", file)
    let response: Response
    try {
      response = await fetch(`/api/v1/animals/${id}/photos`, {
        method: "POST",
        headers: authHeaders(),
        body,
      })
    } catch {
      throw new Error("Не удалось связаться с сервером.")
    }
    if (response.status === 400) {
      throw new Error("Фото: только JPEG или PNG, размер до 5 МБ.")
    }
    if (!response.ok) {
      throw await apiError(response, "Не удалось загрузить фото.")
    }
  }
}

export async function updatePet(id: number, input: PetInput) {
  const response = await request(`/api/v1/animals/${id}`, "PUT", toRequest(input))
  if (!response.ok) {
    throw await apiError(response, "Не удалось сохранить питомца.")
  }
  await markStatus(id, input.status)
}

export async function deletePet(id: number) {
  const response = await request(`/api/v1/animals/${id}`, "DELETE")
  if (!response.ok) {
    throw await apiError(response, "Не удалось удалить питомца.")
  }
}

export async function markPetAdopted(id: number) {
  await markStatus(id, "ADOPTED")
}

async function markStatus(id: number, status: PetStatus) {
  const response = await request(`/api/v1/animals/${id}/status`, "PATCH", { status })
  if (!response.ok) {
    throw await apiError(response, "Не удалось изменить статус.")
  }
}

async function fetchPets(status: PetStatus, species: Species | "") {
  const params = new URLSearchParams({ status })
  if (species) {
    params.set("species", species)
  }
  const response = await request(`/api/v1/shelter/pets?${params}`, "GET")
  if (!response.ok) {
    throw await apiError(response, "Не удалось загрузить питомцев.")
  }
  const body = (await response.json()) as ShelterPetJson[]
  return body.map(fromSummary)
}

function toRequest(input: PetInput) {
  return {
    name: input.name,
    species: input.species,
    otherSpecies: input.species === "OTHER" ? input.speciesOther : null,
    breed: input.breed,
    gender: input.sex,
    birthMonth: input.birthMonth,
    birthYear: input.birthYear,
    description: input.description || null,
  }
}

function fromSummary(item: ShelterPetJson): ShelterPetView {
  const birthMonth = item.birthMonth ?? null
  const birthYear = item.birthYear ?? null
  return {
    id: item.id ?? 0,
    photoUrls: photoUrl(item.photoKey),
    species: item.species ?? "OTHER",
    speciesOther: item.speciesOther ?? null,
    name: item.name ?? "",
    birthMonth,
    birthYear,
    sex: item.gender ?? null,
    breed: item.breed ?? null,
    description: "",
    status: item.status ?? "AVAILABLE",
    age: item.age || formatPetAge(birthMonth, birthYear),
  }
}

function fromDetails(item: AnimalDetailsJson): ShelterPetView {
  const birthMonth = item.birthMonth ?? null
  const birthYear = item.birthYear ?? null
  return {
    id: item.id ?? 0,
    photoUrls: (item.photos ?? [])
      .map((photo) => photo.url)
      .filter((url): url is string => Boolean(url)),
    species: item.species ?? "OTHER",
    speciesOther: item.otherSpecies ?? null,
    name: item.name ?? "",
    birthMonth,
    birthYear,
    sex: item.gender ?? null,
    breed: item.breed ?? null,
    description: item.description ?? "",
    status: item.status ?? "AVAILABLE",
    age: formatPetAge(birthMonth, birthYear),
  }
}

function photoUrl(photoKey: string | null | undefined) {
  if (!photoKey) {
    return []
  }
  if (
    photoKey.startsWith("http://") ||
    photoKey.startsWith("https://") ||
    photoKey.startsWith("data:") ||
    photoKey.startsWith("/")
  ) {
    return [photoKey]
  }
  return [`${PHOTO_PUBLIC_PREFIX}${photoKey}`]
}

async function request(url: string, method: string, body?: unknown) {
  try {
    return await fetch(url, {
      method,
      headers: {
        ...authHeaders(),
        ...(body ? { "Content-Type": "application/json" } : {}),
      },
      body: body ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new Error("Не удалось связаться с сервером.")
  }
}

async function apiError(response: Response, fallback: string) {
  if (response.status === 401 || response.status === 403) {
    return new Error("Сессия истекла. Войдите снова.")
  }
  if (response.status === 400) {
    return new Error("Проверьте данные питомца.")
  }
  if (response.status === 404) {
    return new Error("Питомец не найден.")
  }
  return new Error(fallback)
}

export { SPECIES }
