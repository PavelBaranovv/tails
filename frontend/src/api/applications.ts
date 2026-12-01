import { authHeaders } from "./auth"

export type ApplicationStatus = "NEW" | "IN_PROGRESS" | "PROCESSED"

export type Application = {
  id: number
  animalId: number
  animalName: string
  applicantName: string
  applicantPhone: string
  status: ApplicationStatus
}

export const APPLICATION_STATUSES: { value: ApplicationStatus; label: string }[] = [
  { value: "NEW", label: "Не обработана" },
  { value: "IN_PROGRESS", label: "В работе" },
  { value: "PROCESSED", label: "Обработана" },
]

export function applicationStatusLabel(status: ApplicationStatus) {
  return APPLICATION_STATUSES.find((item) => item.value === status)?.label ?? status
}

export async function createApplication(input: {
  animalId: number
  applicantName: string
  applicantPhone: string
}): Promise<{ id: number }> {
  let response: Response
  try {
    response = await fetch("/api/v1/applications", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(input),
    })
  } catch {
    throw new Error("Не удалось связаться с сервером.")
  }

  if (response.status === 404) {
    throw new Error("Животное не найдено.")
  }
  if (response.status === 409) {
    throw new Error("Заявку можно отправить только на доступное животное.")
  }
  if (response.status === 400) {
    throw new Error("Проверьте имя и телефон.")
  }
  if (!response.ok) {
    throw new Error("Не удалось отправить заявку. Попробуйте позже.")
  }

  const body = (await response.json()) as { id?: number }
  if (body.id == null) {
    throw new Error("Не удалось отправить заявку. Попробуйте позже.")
  }
  return { id: body.id }
}

export async function listShelterApplications(status: ApplicationStatus | "ALL") {
  const query = status === "ALL" ? "" : `?status=${status}`
  const response = await request(`/api/v1/shelter/applications${query}`)
  if (!response.ok) {
    throw await apiError(response, "Не удалось загрузить заявки.")
  }
  const body = (await response.json()) as Partial<Application>[]
  return body.map(toApplication)
}

export async function updateApplicationStatus(id: number, status: ApplicationStatus) {
  const response = await request(`/api/v1/applications/${id}/status`, "PATCH", { status })
  if (!response.ok) {
    throw await apiError(response, "Не удалось изменить статус.")
  }
}

function toApplication(item: Partial<Application>): Application {
  return {
    id: item.id ?? 0,
    animalId: item.animalId ?? 0,
    animalName: item.animalName ?? "",
    applicantName: item.applicantName ?? "",
    applicantPhone: item.applicantPhone ?? "",
    status: item.status ?? "NEW",
  }
}

async function request(url: string, method = "GET", body?: unknown) {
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
    return new Error("Проверьте статус заявки.")
  }
  if (response.status === 404) {
    return new Error("Заявка не найдена.")
  }
  return new Error(fallback)
}
