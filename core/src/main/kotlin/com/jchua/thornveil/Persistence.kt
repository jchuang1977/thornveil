package com.jchua.thornveil

import java.io.*
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.zip.CRC32

interface Storage {
    fun read(): ByteArray?
    fun readBackup(): ByteArray?
    fun commit(bytes: ByteArray)
}

/** Only immutable encoded snapshots cross the single ordered writer boundary. */
class SaveStore(private val storage: Storage) : AutoCloseable {
    private val writer=Executors.newSingleThreadExecutor { task -> Thread(task,"thornveil-save") }
    @Volatile var error=false
        private set
    var recovered=false
        private set
    var loadIssue=""
        private set
    @Volatile var savedGeneration=0L
        private set
    fun load(): SaveData {
        var found=false
        fun read(backup: Boolean): SaveData? = try {
            (if(backup) storage.readBackup() else storage.read())?.let { found=true; decode(it) }
        } catch(e: IOException) { found=true; loadIssue=e.javaClass.simpleName; null }
          catch(e: ClassNotFoundException) { loadIssue=e.javaClass.simpleName; null }
          catch(e: IllegalArgumentException) { loadIssue=e.javaClass.simpleName; null }
        read(false)?.let { return it }
        read(true)?.let { recovered=true; return it }
        if(found) error=true
        return SaveData()
    }
    fun save(data: SaveData) {
        data.generation++
        val generation=data.generation
        val bytes=encode(data)
        writer.execute {
            try { storage.commit(bytes); savedGeneration=generation; error=false }
            catch(_: IOException) { error=true }
        }
    }
    fun flush() { writer.submit {}.get(5,TimeUnit.SECONDS) }
    override fun close() { writer.shutdown(); writer.awaitTermination(5,TimeUnit.SECONDS) }
    companion object {
        fun encode(data: SaveData): ByteArray {
            val payload=ByteArrayOutputStream().also { out -> ObjectOutputStream(out).use { it.writeObject(data) } }.toByteArray()
            return ByteArrayOutputStream().also { out -> DataOutputStream(out).use {
                it.writeInt(0x5448524e); it.writeInt(1); it.writeInt(payload.size)
                it.writeLong(CRC32().apply { update(payload) }.value); it.write(payload)
            } }.toByteArray()
        }
        fun decode(bytes: ByteArray): SaveData = DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            require(input.readInt()==0x5448524e && input.readInt()==1)
            val size=input.readInt(); require(size in 1..16_777_216 && size==input.available()-8)
            val crc=input.readLong(); val payload=ByteArray(size); input.readFully(payload)
            require(CRC32().apply { update(payload) }.value==crc)
            val data=ObjectInputStream(ByteArrayInputStream(payload)).use { it.readObject() as SaveData }
            require(data.version==1 && data.meta.unlocked in 1..3 && data.meta.best.size==3 && data.meta.wins.size==3)
            data.runs.forEach { (difficulty,r) ->
                require(difficulty in listOf("easy","normal","hard") && r.diff==difficulty && r.map in 0..2)
                require(r.phase in listOf("play","level","won","dead") && r.t.isFinite() && r.hp.isFinite())
                require(r.weapons.keys.all { it in WEAPONS } && r.passives.keys.all { it in PASSIVES })
                require(r.weapons.values.all { it in 1..5 } && r.passives.values.all { it in 1..5 })
            }
            data
        }
    }
}
