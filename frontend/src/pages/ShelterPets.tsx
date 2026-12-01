import { useEffect, useRef, useState } from "react"
import { useNavigate } from "react-router-dom"
import {
  deletePet,
  getPet,
  listShelterPets,
  markPetAdopted,
  PET_STATUSES,
  petBreedLabel,
  petSexLabel,
  petSpeciesLabel,
  petStatusLabel,
  SPECIES,
  updatePet,
  createPet,
  uploadPetPhotos,
  type PetStatus,
  type ShelterPetView,
} from "../api/pets"
import type { Species } from "../api/animals"
import FilterMenu from "./FilterMenu.tsx"
import ShelterPetForm from "./ShelterPetForm.tsx"

function ShelterPets() {
  const navigate = useNavigate()
  const [status, setStatus] = useState<PetStatus | "ALL">("AVAILABLE")
  const [species, setSpecies] = useState<Species | "">("")
  const [openFilter, setOpenFilter] = useState<"status" | "species" | null>(null)
  const [editor, setEditor] = useState<number | "new" | null>(null)
  const [editing, setEditing] = useState<ShelterPetView | null>(null)
  const [editorError, setEditorError] = useState("")
  const [pets, setPets] = useState<ShelterPetView[]>([])
  const [loaded, setLoaded] = useState(false)
  const [loadError, setLoadError] = useState("")
  const [actionError, setActionError] = useState("")
  const [busyId, setBusyId] = useState<number | null>(null)
  const [version, setVersion] = useState(0)
  const filtersRef = useRef<HTMLDivElement>(null)
  const createdId = useRef<number | null>(null)

  useEffect(() => {
    function close(event: PointerEvent) {
      if (!filtersRef.current?.contains(event.target as Node)) {
        setOpenFilter(null)
      }
    }
    document.addEventListener("pointerdown", close)
    return () => document.removeEventListener("pointerdown", close)
  }, [])

  useEffect(() => {
    let cancelled = false
    setLoaded(false)
    setLoadError("")
    listShelterPets(status, species)
      .then((found) => {
        if (!cancelled) {
          setPets(found)
          setLoaded(true)
        }
      })
      .catch((reason: unknown) => {
        if (!cancelled) {
          setPets([])
          setLoaded(true)
          setLoadError(reason instanceof Error ? reason.message : "Не удалось загрузить питомцев.")
        }
      })
    return () => {
      cancelled = true
    }
  }, [status, species, version])

  useEffect(() => {
    createdId.current = null
  }, [editor])

  useEffect(() => {
    if (typeof editor !== "number") {
      setEditing(null)
      setEditorError("")
      return
    }
    let cancelled = false
    setEditing(null)
    setEditorError("")
    getPet(editor)
      .then((found) => {
        if (cancelled) {
          return
        }
        if (!found) {
          setEditorError("Питомец не найден.")
          return
        }
        setEditing(found)
      })
      .catch((reason: unknown) => {
        if (!cancelled) {
          setEditorError(reason instanceof Error ? reason.message : "Не удалось загрузить питомца.")
        }
      })
    return () => {
      cancelled = true
    }
  }, [editor])

  function closeEditor() {
    setEditor(null)
  }

  async function adopt(id: number) {
    setBusyId(id)
    setActionError("")
    try {
      await markPetAdopted(id)
      setVersion((current) => current + 1)
    } catch (reason) {
      setActionError(reason instanceof Error ? reason.message : "Не удалось изменить статус.")
    } finally {
      setBusyId(null)
    }
  }

  if (editor !== null) {
    if (editor !== "new" && !editing) {
      return (
        <section className="cabinet__panel">
          <p className={editorError ? "pets__error" : "pets__empty"}>{editorError || "Загрузка..."}</p>
          {editorError && (
            <button className="pet-form__cancel" type="button" onClick={closeEditor}>
              Отмена
            </button>
          )}
        </section>
      )
    }

    return (
      <section className="cabinet__panel">
        <ShelterPetForm
          key={editor}
          pet={editing}
          onCancel={closeEditor}
          onDelete={async () => {
            if (!editing) {
              return
            }
            await deletePet(editing.id)
            setVersion((current) => current + 1)
            closeEditor()
          }}
          onSave={async (input, photos) => {
            let id = editing?.id ?? createdId.current
            if (id == null) {
              id = await createPet(input)
              createdId.current = id
            } else {
              await updatePet(id, input)
            }
            if (photos.length > 0) {
              await uploadPetPhotos(id, photos)
            }
            setVersion((current) => current + 1)
            closeEditor()
          }}
        />
      </section>
    )
  }

  return (
    <div className="pets">
      <div className="pets__toolbar">
        <div className="pets__filters" ref={filtersRef}>
          <FilterMenu
            label="Статус"
            value={status}
            tone="dark"
            open={openFilter === "status"}
            onToggle={() => setOpenFilter((current) => (current === "status" ? null : "status"))}
            onChange={(value) => {
              setStatus(value as PetStatus | "ALL")
              setOpenFilter(null)
            }}
            options={[
              ...PET_STATUSES.map((item) => ({ value: item.value, label: item.label })),
              { value: "ALL", label: "Все" },
            ]}
          />
          <FilterMenu
            label="Вид"
            value={species}
            tone="dark"
            open={openFilter === "species"}
            onToggle={() => setOpenFilter((current) => (current === "species" ? null : "species"))}
            onChange={(value) => {
              setSpecies(value as Species | "")
              setOpenFilter(null)
            }}
            options={[
              { value: "", label: "Все виды" },
              ...SPECIES.map((item) => ({ value: item.value, label: item.label })),
            ]}
          />
        </div>
        <button type="button" className="pets__add" onClick={() => setEditor("new")}>
          Добавить нового питомца
        </button>
      </div>
      <section className="cabinet__panel">
        {actionError && <p className="pets__error">{actionError}</p>}
        {loadError ? (
          <p className="pets__empty">{loadError}</p>
        ) : !loaded ? (
          <p className="pets__empty">Загрузка...</p>
        ) : pets.length === 0 ? (
          <p className="pets__empty">Нет питомцев</p>
        ) : (
          <ul className="pets__list">
            {pets.map((pet) => (
              <li
                key={pet.id}
                className="pets__row"
                tabIndex={0}
                onClick={() =>
                  navigate(`/animals/${pet.id}`, { state: { backTo: "/shelter/pets" } })
                }
                onKeyDown={(event) => {
                  if (event.key === "Enter" && event.target === event.currentTarget) {
                    navigate(`/animals/${pet.id}`, { state: { backTo: "/shelter/pets" } })
                  }
                }}
              >
                {pet.photoUrls[0] ? (
                  <img src={pet.photoUrls[0]} alt="" />
                ) : (
                  <span className="pets__photo" />
                )}
                <div className="pets__info">
                  <h2>{pet.name}</h2>
                  <div className="pets__facts">
                    <span>{petSpeciesLabel(pet)}</span>
                    <span>{petSexLabel(pet.sex)}</span>
                    <span>{pet.age}</span>
                    <span>{petBreedLabel(pet.breed)}</span>
                    <span>{petStatusLabel(pet.status, pet.sex)}</span>
                  </div>
                </div>
                <div className="pets__actions" onClick={(event) => event.stopPropagation()}>
                  <button type="button" disabled={busyId === pet.id} onClick={() => adopt(pet.id)}>
                    Приютили
                  </button>
                  <button type="button" onClick={() => setEditor(pet.id)}>
                    Редактировать
                  </button>
                </div>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  )
}

export default ShelterPets
