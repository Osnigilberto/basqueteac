import Image from 'next/image'
import styles from './AppBrand.module.css'

// Marca do app no topo das telas internas: selo + "Antônio Carlos / Farmers",
// igual ao cabeçalho do site.
export default function AppBrand() {
  return (
    <div className={styles.brand}>
      <Image src="/img/circular.png" alt="" width={32} height={32} className={styles.selo} />
      <span className={styles.nome}>
        <small>Antônio Carlos</small>
        Farmers
      </span>
    </div>
  )
}
