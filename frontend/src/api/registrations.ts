export type ShelterRegistration = {
  id: number
  name: string
  district: string
  address: string
  contactName: string
  phone: string
  email: string
  password: string
}

const registrations: ShelterRegistration[] = [
  {
    id: 1,
    name: "Тихий двор",
    district: "Калининский",
    address: "проспект Науки, 15",
    contactName: "Ольга Соколова",
    phone: "+79993334455",
    email: "tihiy@tails.local",
    password: "password123",
  },
]

export function listShelterRegistrations() {
  return registrations.map((request) => ({ ...request }))
}

export async function createShelterRegistration(input: Omit<ShelterRegistration, "id">) {
  let response: Response
  try {
    response = await fetch("/api/v1/auth/register-shelter", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        name: input.name,
        district: input.district,
        address: input.address,
        contactName: input.contactName,
        phone: input.phone,
        email: input.email,
        password: input.password,
      }),
    })
  } catch {
    throw new Error("Не удалось связаться с сервером.")
  }

  if (response.status === 409) {
    throw new Error("Приют или заявка с таким email уже есть.")
  }
  if (response.status === 400) {
    throw new Error("Проверьте данные заявки.")
  }
  if (!response.ok) {
    throw new Error("Не удалось отправить заявку. Попробуйте позже.")
  }

  const body = (await response.json()) as { registrationRequestId?: number }
  if (body.registrationRequestId == null) {
    throw new Error("Не удалось отправить заявку. Попробуйте позже.")
  }
  return { id: body.registrationRequestId }
}

export function takeShelterRegistration(id: number) {
  const index = registrations.findIndex((request) => request.id === id)
  if (index < 0) {
    return null
  }
  const [request] = registrations.splice(index, 1)
  return request
}
