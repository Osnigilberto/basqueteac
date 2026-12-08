    // Service worker mínimo: cacheia o essencial pra abrir mesmo sem internet,
    // mas sempre busca a versão mais nova da rede primeiro (importante porque
    // o app depende de dados em tempo real do Firestore, não queremos servir
    // telas "velhas" por engano)

    const CACHE_NAME = 'basqueteac-v2'

    const PRECACHE_ASSETS = ['/app', '/favicon.ico', '/icon.png']

    self.addEventListener('install', (event) => {
    event.waitUntil(caches.open(CACHE_NAME).then((cache) => cache.addAll(PRECACHE_ASSETS)))
    self.skipWaiting()
    })

    self.addEventListener('activate', (event) => {
    event.waitUntil(
        caches
        .keys()
        .then((keys) => Promise.all(keys.filter((key) => key !== CACHE_NAME).map((key) => caches.delete(key))))
    )
    self.clients.claim()
    })

    self.addEventListener('fetch', (event) => {
    // Só intercepta GET da própria origem — deixa Firestore, Cloudinary,
    // fotos do Google, etc. passarem direto sem interferência
    if (event.request.method !== 'GET' || !event.request.url.startsWith(self.location.origin)) {
        return
    }

    event.respondWith(
        fetch(event.request)
        .then((response) => {
            // A Cache API só aceita respostas completas (status 200) — respostas
            // parciais (206, comuns em arquivos de áudio) não podem ser cacheadas
            if (response.status === 200) {
            const responseClone = response.clone()
            caches.open(CACHE_NAME).then((cache) => cache.put(event.request, responseClone))
            }
            return response
        })
        .catch(() => caches.match(event.request).then((cached) => cached || caches.match('/app')))
    )
    })
    // Avisos push (FCM): treino amanhã, resultado do jogo, novo desafio da turma.
    // Enviados por web/src/lib/notificar.js; o toque abre o link do aviso.
    self.addEventListener('push', (event) => {
    let d = {}
    try { d = event.data ? event.data.json() : {} } catch { d = {} }
    const n = d.notification || {}
    const dados = d.data || {}
    const titulo = n.title || dados.titulo || 'Farmers'
    event.waitUntil(
        self.registration.showNotification(titulo, {
        body: n.body || dados.corpo || '',
        icon: '/android-chrome-192x192.png',
        badge: '/favicon-32x32.png',
        data: { link: (d.fcmOptions && d.fcmOptions.link) || dados.link || '/app' },
        })
    )
    })

    self.addEventListener('notificationclick', (event) => {
    event.notification.close()
    const link = new URL((event.notification.data && event.notification.data.link) || '/app', self.location.origin).href
    event.waitUntil(
        self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((abertas) => {
        const aba = abertas.find((c) => c.url.startsWith(self.location.origin))
        if (aba) return aba.navigate(link).then((c) => (c || aba).focus())
        return self.clients.openWindow(link)
        })
    )
    })
