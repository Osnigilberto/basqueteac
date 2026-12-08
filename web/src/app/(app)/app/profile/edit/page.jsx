    'use client'

    import { useEffect, useRef, useState } from 'react'
    import { useRouter } from 'next/navigation'
    import Image from 'next/image'
    import { doc, getDoc, setDoc, serverTimestamp } from 'firebase/firestore'
    import { ref, uploadBytes, getDownloadURL } from 'firebase/storage'
    import { ArrowLeft, CheckCircle2, HelpCircle, Loader2 } from 'lucide-react'
    import { useAuth } from '@/hooks/useAuth'
    import { db, storage } from '@/lib/firebase'
    import { POSITIONS, calculateAge } from '@/lib/format'
    import BottomNav from '@/components/BottomNav/BottomNav'
    import styles from './page.module.css'
    import AppBrand from '@/components/AppBrand/AppBrand'

    // Recorta a imagem no centro em formato quadrado e redimensiona antes de
    // enviar — deixa o arquivo bem mais leve e sempre quadrado, sem precisar
    // de nenhuma interface de recorte manual
    function cropAndResizeImage(file, size = 480) {
    return new Promise((resolve, reject) => {
        const img = new window.Image()
        const url = URL.createObjectURL(file)

        img.onload = () => {
        const minSide = Math.min(img.width, img.height)
        const sx = (img.width - minSide) / 2
        const sy = (img.height - minSide) / 2

        const canvas = document.createElement('canvas')
        canvas.width = size
        canvas.height = size
        const ctx = canvas.getContext('2d')
        ctx.drawImage(img, sx, sy, minSide, minSide, 0, 0, size, size)

        canvas.toBlob(
            (blob) => {
            URL.revokeObjectURL(url)
            if (blob) resolve(blob)
            else reject(new Error('Falha ao gerar a imagem'))
            },
            'image/jpeg',
            0.85
        )
        }

        img.onerror = () => {
        URL.revokeObjectURL(url)
        reject(new Error('Falha ao carregar a imagem'))
        }

        img.src = url
    })
    }

    export default function EditProfilePage() {
    const router = useRouter()
    const { user, loading } = useAuth()

    // Estado do formulário
    const [form, setForm] = useState({
        name: '',
        nickname: '',
        numero: '',
        usoDeImagem: false,
        city: '',
        birthDate: '',
        height: '',
        weight: '',
        positions: [],
        photoURL: '',
    })
    const [loadingProfile, setLoadingProfile] = useState(true)
    const [saving, setSaving] = useState(false)
    const [saved, setSaved] = useState(false)
    const [uploadingPhoto, setUploadingPhoto] = useState(false)

    // Controla qual tooltip de posição está aberto (só um por vez)
    const [infoOpen, setInfoOpen] = useState(null)
    const positionsRef = useRef(null)
    const fileInputRef = useRef(null)

    // Protege a rota: sem usuário logado, volta pra landing
    useEffect(() => {
        if (!loading && !user) router.push('/app')
    }, [loading, user, router])

    // Carrega os dados salvos do Firestore pra preencher o formulário
    useEffect(() => {
        if (!user) return

        async function loadProfile() {
        const ref = doc(db, 'users', user.uid)
        const snap = await getDoc(ref)

        if (snap.exists()) {
            const data = snap.data()
            setForm({
            name: data.name ?? user.displayName ?? '',
            nickname: data.nickname ?? '',
            numero: data.numero != null ? String(data.numero) : '',
            usoDeImagem: data.usoDeImagem === true,
            city: data.city ?? '',
            birthDate: data.birthDate ?? '',
            height: data.height ?? '',
            weight: data.weight ?? '',
            positions: data.positions ?? [],
            photoURL: data.photoURL || user.photoURL || '',
            })
        } else {
            setForm((prev) => ({
            ...prev,
            name: user.displayName ?? '',
            photoURL: user.photoURL ?? '',
            }))
        }
        setLoadingProfile(false)
        }

        loadProfile()
    }, [user])

    // Fecha o tooltip de posição ao clicar fora da área de posições
    useEffect(() => {
        function handleClickOutside(event) {
        if (positionsRef.current && !positionsRef.current.contains(event.target)) {
            setInfoOpen(null)
        }
        }
        document.addEventListener('mousedown', handleClickOutside)
        return () => document.removeEventListener('mousedown', handleClickOutside)
    }, [])

    // Marca/desmarca uma posição no array de posições selecionadas
    function togglePosition(id) {
        setForm((prev) => ({
        ...prev,
        positions: prev.positions.includes(id)
            ? prev.positions.filter((p) => p !== id)
            : [...prev.positions, id],
        }))
    }

    // Salva a foto direto no Firestore assim que o upload termina —
    // não espera o botão "Salvar perfil", pra não perder o upload se
    // a pessoa sair da página antes de salvar o resto do formulário
    async function savePhoto(url) {
        setForm((prev) => ({ ...prev, photoURL: url }))
        const ref = doc(db, 'users', user.uid)
        await setDoc(ref, { photoURL: url, updatedAt: serverTimestamp() }, { merge: true })
    }

    // Pega o arquivo escolhido, recorta/redimensiona, sobe pro Firebase
    // Storage (sempre no mesmo caminho — sobrescreve a foto anterior em
    // vez de acumular arquivos antigos) e salva a URL final no perfil
    async function handlePhotoSelected(event) {
        const file = event.target.files?.[0]
        event.target.value = '' // permite escolher o mesmo arquivo de novo depois, se quiser
        if (!file) return

        if (!file.type.startsWith('image/')) {
        alert('Escolhe um arquivo de imagem (JPG ou PNG).')
        return
        }
        if (file.size > 8_000_000) {
        alert('Imagem muito grande — escolhe uma de até 8MB.')
        return
        }

        setUploadingPhoto(true)
        try {
        const blob = await cropAndResizeImage(file)
        const storageRef = ref(storage, `avatars/${user.uid}/profile.jpg`)
        await uploadBytes(storageRef, blob, { contentType: 'image/jpeg' })
        const url = await getDownloadURL(storageRef)
        await savePhoto(url)
        } catch (error) {
        console.error('[handlePhotoSelected]', error)
        alert('Não foi possível enviar a foto. Tenta de novo.')
        } finally {
        setUploadingPhoto(false)
        }
    }

    // Salva todos os campos do formulário no Firestore
    async function handleSave(event) {
        event.preventDefault()
        setSaving(true)

        const ref = doc(db, 'users', user.uid)
        await setDoc(
        ref,
        {
            name: form.name,
            nickname: form.nickname,
            // Menor: quem decide é o responsável (consentimento); aqui só vale para 18+.
            usoDeImagem: (calculateAge(form.birthDate) ?? 0) >= 18 && form.usoDeImagem,
            numero: form.numero !== '' ? Math.min(99, Math.max(0, Number(form.numero) || 0)) : null,
            city: form.city,
            birthDate: form.birthDate,
            height: form.height ? Number(form.height) : null,
            weight: form.weight ? Number(form.weight) : null,
            positions: form.positions,
            updatedAt: serverTimestamp(),
        },
        { merge: true }
        )

        setSaving(false)
        setSaved(true)

        // Mostra o toast por um instante antes de voltar pro perfil
        setTimeout(() => {
        router.push('/app/profile')
        }, 1200)
    }

    // Evita "flash" de conteúdo antes de confirmar login + carregar dados
    if (loading || !user || loadingProfile) return null

    const age = calculateAge(form.birthDate)

    return (
        <main className={styles.page}>
        <header className={styles.header}>
            <button className={styles.backButton} onClick={() => router.push('/app/profile')} aria-label="Voltar ao perfil">
            <ArrowLeft size={18} />
            </button>
            <AppBrand />
        </header>

        <div className={styles.content}>
            <h1 className={styles.title}>Editar perfil</h1>

            <div className={styles.avatarRow}>
            {form.photoURL && (
                <Image
                src={form.photoURL}
                alt={form.name || user.displayName}
                width={72}
                height={72}
                className={styles.avatar}
                />
            )}
            <div className={styles.avatarActions}>
                <input
                ref={fileInputRef}
                type="file"
                accept="image/*"
                className={styles.hiddenFileInput}
                onChange={handlePhotoSelected}
                />
                <button
                type="button"
                className={styles.changePhotoButton}
                onClick={() => fileInputRef.current?.click()}
                disabled={uploadingPhoto}
                >
                {uploadingPhoto && <Loader2 size={16} className={styles.spin} />}
                {uploadingPhoto ? 'Enviando...' : 'Alterar foto'}
                </button>
                <p className={styles.avatarHint}>JPG ou PNG, recortado em quadrado.</p>
            </div>
            </div>

            <form className={styles.form} onSubmit={handleSave}>
            <label className={styles.field}>
                <span className={styles.label}>Nome completo</span>
                <input
                className={styles.input}
                type="text"
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                placeholder="Seu nome completo"
                />
            </label>

            <label className={styles.field}>
                <span className={styles.label}>Apelido</span>
                <input
                className={styles.input}
                type="text"
                value={form.nickname}
                onChange={(e) => setForm({ ...form, nickname: e.target.value })}
                placeholder="Como te chamam na quadra"
                />
            </label>

            <label className={styles.field}>
                <span className={styles.label}>Número da camisa</span>
                <input
                className={styles.input}
                type="number"
                inputMode="numeric"
                min={0}
                max={99}
                value={form.numero}
                onChange={(e) => setForm({ ...form, numero: e.target.value.slice(0, 2) })}
                placeholder="23"
                />
            </label>

            <label className={styles.field}>
                <span className={styles.label}>Cidade</span>
                <input
                className={styles.input}
                type="text"
                value={form.city}
                onChange={(e) => setForm({ ...form, city: e.target.value })}
                placeholder="Sua cidade"
                />
            </label>

            <label className={styles.field}>
                <span className={styles.label}>Data de nascimento</span>
                <input
                className={styles.input}
                type="date"
                value={form.birthDate}
                onChange={(e) => setForm({ ...form, birthDate: e.target.value })}
                />
                {age !== null && <p className={styles.fieldHint}>{age} anos</p>}
            </label>

            <div className={styles.field}>
                <span className={styles.label}>Uso de imagem</span>
                {age !== null && age >= 18 ? (
                <label className={styles.checkboxLabel} style={{ alignItems: 'flex-start' }}>
                    <input
                    type="checkbox"
                    checked={form.usoDeImagem}
                    onChange={(e) => setForm({ ...form, usoDeImagem: e.target.checked })}
                    />
                    <span>Autorizo o uso da minha foto em jogos e treinos nas redes sociais da associação (ex.: cartão de MVP). Posso desmarcar quando quiser.</span>
                </label>
                ) : (
                <p className={styles.fieldHint}>
                    {age === null ? 'Preencha a data de nascimento.' : 'Como você é menor de idade, quem autoriza o uso da sua foto é o seu responsável.'}
                </p>
                )}
            </div>

            <div className={styles.row}>
                <label className={styles.field}>
                <span className={styles.label}>Altura (cm)</span>
                <input
                    className={styles.input}
                    type="number"
                    min={100}
                    max={250}
                    value={form.height}
                    onChange={(e) => setForm({ ...form, height: e.target.value })}
                    placeholder="178"
                />
                </label>

                <label className={styles.field}>
                <span className={styles.label}>Peso (kg)</span>
                <input
                    className={styles.input}
                    type="number"
                    min={30}
                    max={200}
                    value={form.weight}
                    onChange={(e) => setForm({ ...form, weight: e.target.value })}
                    placeholder="75"
                />
                </label>
            </div>

            <div className={styles.field}>
                <span className={styles.label}>Posições</span>
                <div className={styles.checkboxGrid} ref={positionsRef}>
                {POSITIONS.map((position) => (
                    <div key={position.id} className={styles.checkboxOption}>
                    <label className={styles.checkboxLabel}>
                        <input
                        type="checkbox"
                        checked={form.positions.includes(position.id)}
                        onChange={() => togglePosition(position.id)}
                        />
                        {position.label} <span className={styles.positionAbbr}>({position.id})</span>
                    </label>

                    <button
                        type="button"
                        className={styles.infoButton}
                        aria-label={`O que faz ${position.label}`}
                        onClick={() => setInfoOpen(infoOpen === position.id ? null : position.id)}
                    >
                        <HelpCircle size={16} />
                    </button>

                    {infoOpen === position.id && (
                        <div className={styles.infoTooltip} role="tooltip">
                        {position.description}
                        </div>
                    )}
                    </div>
                ))}
                </div>
            </div>

            <button className={styles.saveButton} type="submit" disabled={saving || saved}>
                {saving && <Loader2 size={16} className={styles.spin} />}
                {saving ? 'Salvando...' : 'Salvar perfil'}
            </button>
            </form>
        </div>

        {saved && (
            <div className={styles.toast} role="status">
            <CheckCircle2 size={18} />
            Perfil salvo!
            </div>
        )}

        <BottomNav />
        </main>
    )
    }