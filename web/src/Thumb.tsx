import { iconEmoji } from './api'

/** Miniatura ćwiczenia: obrazek, a gdy go brak – emoji. */
export default function Thumb({ imageUrl, icon, alt, large }: {
  imageUrl: string | null; icon: string; alt: string; large?: boolean
}) {
  return (
    <span className={large ? 'thumb large' : 'thumb'}>
      {imageUrl ? <img src={imageUrl} alt={alt} loading="lazy" /> : iconEmoji(icon)}
    </span>
  )
}
