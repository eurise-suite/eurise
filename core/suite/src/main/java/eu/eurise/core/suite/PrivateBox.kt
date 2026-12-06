package eu.eurise.core.suite

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Foto «Private» (tavola della Fotocamera, 6 dicembre 2026): la Fotocamera cifra la foto in memoria con la chiave
 * pubblica della cartella protetta della Galleria e gliela consegna; solo la Galleria, a cartella aperta, la apre. La
 * foto non passa mai dal Rullino né da MediaStore, e la Fotocamera non può rileggerla.
 *
 * Schema (ECIES): chiave usa e getta P-256 per ogni foto, ECDH con la chiave della Galleria, HKDF-SHA256 (sale = la chiave
 * usa e getta, info = [INFO]) → AES-256-GCM. Intestazione autenticata (AAD): versione e chiave usa e getta.
 * Formato: «EUPV1» | lunghezza (2 byte) e chiave usa e getta X.509 | nonce (12) | cifrato+tag di
 * (lunghezza (4) e metadati JSON in UTF-8 | foto).
 * P-256 e non X25519: c'è su tutti gli Android dal 26 in su, X25519 solo dal 33.
 */
object PrivateBox {
    private val MAGIC = "EUPV1".toByteArray(StandardCharsets.US_ASCII)
    private const val INFO = "eurise-galleria-privata-v1"
    /** Oltre questa misura una consegna si rifiuta (una foto della Notte sta sotto i 20 MB). */
    const val MAX_BYTES = 64L * 1024 * 1024

    class Opened(val meta: String, val data: ByteArray)

    class Broken(message: String) : Exception(message)

    fun newKeyPair(): KeyPair = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1"), SecureRandom()) }.generateKeyPair()

    fun publicKey(x509: ByteArray): PublicKey = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(x509))

    fun privateKey(pkcs8: ByteArray): PrivateKey = KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(pkcs8))

    /** Cifra [data] con i suoi metadati ([meta], JSON) per il possessore di [recipient]. */
    fun seal(recipient: PublicKey, meta: String, data: ByteArray): ByteArray {
        val eph = newKeyPair()
        val ephBytes = eph.public.encoded
        val key = derive(eph.private, recipient, ephBytes)
        val nonce = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val header = ByteArrayOutputStream().also { o ->
            o.write(MAGIC)
            DataOutputStream(o).writeShort(ephBytes.size)
            o.write(ephBytes)
        }.toByteArray()
        val metaBytes = meta.toByteArray(StandardCharsets.UTF_8)
        val plain = ByteArrayOutputStream(4 + metaBytes.size + data.size).also { o ->
            DataOutputStream(o).writeInt(metaBytes.size)
            o.write(metaBytes)
            o.write(data)
        }.toByteArray()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
        cipher.updateAAD(header)
        val sealed = cipher.doFinal(plain)
        plain.fill(0)
        key.fill(0)
        return header + nonce + sealed
    }

    /** Apre un pacchetto di [seal]; [Broken] se è stato toccato, troncato o non è per questa chiave. */
    fun open(own: PrivateKey, box: ByteArray): Opened {
        if (box.size < MAGIC.size + 2 + 12 + 16 || !box.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) throw Broken("formato")
        val input = DataInputStream(box.inputStream(MAGIC.size, box.size - MAGIC.size))
        val ephLen = input.readUnsignedShort()
        val headerLen = MAGIC.size + 2 + ephLen
        if (ephLen !in 64..200 || box.size < headerLen + 12 + 16) throw Broken("formato")
        val ephBytes = box.copyOfRange(MAGIC.size + 2, headerLen)
        val key = runCatching { derive(own, publicKey(ephBytes), ephBytes) }.getOrElse { throw Broken("chiave") }
        val plain = try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, box, headerLen, 12))
            cipher.updateAAD(box, 0, headerLen)
            cipher.doFinal(box, headerLen + 12, box.size - headerLen - 12)
        } catch (e: java.security.GeneralSecurityException) {
            throw Broken("non autentico")
        } finally {
            key.fill(0)
        }
        val metaLen = DataInputStream(plain.inputStream()).readInt()
        if (metaLen < 0 || metaLen > plain.size - 4) throw Broken("metadati")
        val meta = String(plain, 4, metaLen, StandardCharsets.UTF_8)
        val data = plain.copyOfRange(4 + metaLen, plain.size)
        plain.fill(0)
        return Opened(meta, data)
    }

    private fun derive(own: PrivateKey, other: PublicKey, salt: ByteArray): ByteArray {
        val shared = KeyAgreement.getInstance("ECDH").apply { init(own); doPhase(other, true) }.generateSecret()
        // HKDF-SHA256 (RFC 5869), un solo blocco: 32 byte.
        val prk = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(salt, "HmacSHA256")) }.doFinal(shared)
        shared.fill(0)
        val okm = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(prk, "HmacSHA256")) }
            .doFinal(INFO.toByteArray(StandardCharsets.US_ASCII) + byteArrayOf(1))
        prk.fill(0)
        return okm
    }
}
