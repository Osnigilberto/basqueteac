package com.basqueteac.app.data

/** Local marcado no mapa (pin): coordenadas e o endereço que a busca devolveu. Firestore: localGeo {lat, lng} + endereco. */
data class PontoMapa(val lat: Double, val lng: Double, val endereco: String = "") {
    fun paraMapa() = mapOf("lat" to lat, "lng" to lng)

    companion object {
        fun de(geo: Any?, endereco: String?): PontoMapa? {
            val m = geo as? Map<*, *> ?: return null
            val lat = (m["lat"] as? Number)?.toDouble() ?: return null
            val lng = (m["lng"] as? Number)?.toDouble() ?: return null
            return PontoMapa(lat, lng, endereco.orEmpty())
        }
    }
}
