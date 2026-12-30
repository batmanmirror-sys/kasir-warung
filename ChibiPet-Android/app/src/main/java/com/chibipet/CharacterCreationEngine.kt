package com.chibipet

import kotlin.random.Random

/** Breeding creates offspring; Jogress creates a separate fusion result. */
object CharacterCreationEngine {
    private val traitPool = listOf("ceria","tenang","pemberani","pemalu","penasaran","penyayang","aktif","bijaksana","usil","setia")

    fun breed(a:CharacterProfile,b:CharacterProfile,name:String,seed:Int):CharacterProfile {
        require(a.id!=b.id) { "Pilih dua karakter yang berbeda." }
        val random=Random(seed)
        val traits=inheritTraits(a,b,random)
        return CharacterProfile.starter(safeName(name,"Anak ${a.name}"),maxOf(a.generation,b.generation)+1,listOf(a.id,b.id)).copy(
            personality=traits.joinToString(", "), hairColor=mixColor(a.hairColor,b.hairColor,random),
            outfitColor=mixColor(a.outfitColor,b.outfitColor,random),accentColor=mixColor(a.accentColor,b.accentColor,random),
            skinColor=mixColor(a.skinColor,b.skinColor,random),traits=traits,originType="breeding",
            lifeStage="egg",memorySummary="Menetas dari ${a.name} dan ${b.name}."
        )
    }

    fun jogress(a:CharacterProfile,b:CharacterProfile,name:String,seed:Int):CharacterProfile {
        require(a.id!=b.id) { "Jogress membutuhkan dua karakter berbeda." }
        val random=Random(seed)
        val traits=(a.traits+b.traits).distinct().shuffled(random).take(4).ifEmpty { traitPool.shuffled(random).take(2) }
        return CharacterProfile.starter(safeName(name,"${a.name}-${b.name}"),maxOf(a.generation,b.generation),listOf(a.id,b.id)).copy(
            personality=traits.joinToString(", "),hairColor=mixColor(a.hairColor,b.hairColor,random),
            outfitColor=mixColor(a.outfitColor,b.outfitColor,random),accentColor=mixColor(a.accentColor,b.accentColor,random),
            skinColor=mixColor(a.skinColor,b.skinColor,random),traits=traits,originType="jogress",
            lifeStage="adult",memorySummary="Hasil Jogress ${a.name} + ${b.name}."
        )
    }

    private fun inheritTraits(a:CharacterProfile,b:CharacterProfile,r:Random):List<String> {
        val traits=(a.traits+b.traits).distinct().shuffled(r).take(3).toMutableList()
        if(r.nextInt(100)<12) traits.add(traitPool.random(r))
        if(traits.isEmpty()) traits.addAll(traitPool.shuffled(r).take(2))
        return traits.distinct()
    }

    private fun mixColor(a:Long,b:Long,r:Random):Long {
        val chosen=if(r.nextBoolean()) a else b
        val other=if(chosen==a) b else a
        if(r.nextInt(100)>=18) return chosen
        var mixed=0L
        for(shift in listOf(0,8,16,24)) {
            val x=(chosen shr shift) and 0xFF; val y=(other shr shift) and 0xFF
            mixed=mixed or (((x+y)/2) shl shift)
        }
        return mixed
    }
    private fun safeName(value:String,fallback:String)=value.trim().take(24).ifBlank { fallback.take(24) }
}
