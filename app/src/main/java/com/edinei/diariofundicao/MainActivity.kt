package com.edinei.diariofundicao

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val fundo = Color.parseColor("#14161A")
    private val cartao = Color.parseColor("#1E2229")
    private val texto = Color.parseColor("#F2F3F5")
    private val destaque = Color.parseColor("#FF7A1A")
    private val suave = Color.parseColor("#9AA3B2")

    private lateinit var historico: TextView
    private val campos = mutableMapOf<String, EditText>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(fundo)
            setPadding(40, 48, 40, 48)
        }
        raiz.addView(titulo("📓 Diário de Fundição", 28f, destaque))
        raiz.addView(titulo("Registro de corridas e teores", 16f))
        raiz.addView(titulo("Feito por Edinei • Versão 1.0", 14f, destaque))

        val hoje = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date())
        campo(raiz, "data", "Data", hoje, numerico = false)
        campo(raiz, "corrida", "Nº da corrida / forno", "", numerico = false)
        campo(raiz, "peso", "Peso da carga (kg)", "")
        linhaTeor(raiz, "Carbono (C)", "c")
        linhaTeor(raiz, "Silício (Si)", "si")
        linhaTeor(raiz, "Manganês (Mn)", "mn")
        campo(raiz, "adicoes", "Adições (aço, aditivos...)", "", numerico = false)
        campo(raiz, "obs", "Observações", "", numerico = false)

        raiz.addView(botao("💾 SALVAR CORRIDA", destaque) { salvar() })
        raiz.addView(botao("📤 COMPARTILHAR HISTÓRICO", cartao) { compartilhar() })
        raiz.addView(botao("🗑️ APAGAR ÚLTIMA CORRIDA", cartao) { apagarUltima() })

        raiz.addView(titulo("\n📜 Histórico", 20f, destaque))
        historico = TextView(this).apply {
            setTextColor(texto); textSize = 15f
            setBackgroundColor(cartao); setPadding(28, 28, 28, 28)
        }
        raiz.addView(historico)
        raiz.addView(titulo("\n✍️ Feito por Edinei — Diário de Fundição v1.0", 14f, destaque).apply {
            gravity = Gravity.CENTER
        })
        setContentView(ScrollView(this).apply { setBackgroundColor(fundo); addView(raiz) })
        mostrarHistorico()
    }

    private fun titulo(t: String, tamanho: Float, cor: Int = texto) = TextView(this).apply {
        text = t; textSize = tamanho; setTextColor(cor)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setPadding(0, 8, 0, 8)
    }

    private fun campo(raiz: LinearLayout, chave: String, rotulo: String, valor: String, numerico: Boolean = true) {
        raiz.addView(titulo(rotulo, 15f, suave))
        val e = EditText(this).apply {
            setText(valor); setTextColor(texto); setHintTextColor(suave)
            setBackgroundColor(cartao); setPadding(28, 24, 28, 24); textSize = 17f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 18 }
            if (numerico) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        campos[chave] = e
        raiz.addView(e)
    }

    private fun linhaTeor(raiz: LinearLayout, nome: String, chave: String) {
        raiz.addView(titulo("$nome — antes % / depois %", 15f, suave))
        val linha = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((sufixo, dica) in listOf("antes" to "Antes %", "depois" to "Depois %")) {
            val e = EditText(this).apply {
                hint = dica; setTextColor(texto); setHintTextColor(suave)
                setBackgroundColor(cartao); setPadding(28, 24, 28, 24); textSize = 17f
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { marginEnd = 12; bottomMargin = 18 }
            }
            campos[chave + sufixo] = e
            linha.addView(e)
        }
        raiz.addView(linha)
    }

    private fun botao(t: String, cor: Int, acao: () -> Unit) = Button(this).apply {
        text = t; textSize = 16f; setTextColor(if (cor == destaque) Color.WHITE else texto)
        setBackgroundColor(cor); setPadding(0, 28, 0, 28)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 14 }
        setOnClickListener { acao() }
    }

    private fun prefs() = getSharedPreferences("diario", Context.MODE_PRIVATE)
    private fun corridas(): JSONArray =
        try { JSONArray(prefs().getString("corridas", "[]")) } catch (e: Exception) { JSONArray() }

    private fun salvar() {
        val o = JSONObject()
        for ((chave, campo) in campos) o.put(chave, campo.text.toString().trim())
        if (o.optString("peso").isEmpty() && o.optString("cantes").isEmpty()) {
            Toast.makeText(this, "Preencha pelo menos o peso ou um teor.", Toast.LENGTH_LONG).show()
            return
        }
        val lista = corridas(); lista.put(o)
        prefs().edit().putString("corridas", lista.toString()).apply()
        Toast.makeText(this, "✅ Corrida salva no diário!", Toast.LENGTH_LONG).show()
        mostrarHistorico()
    }

    private fun apagarUltima() {
        val lista = corridas()
        if (lista.length() == 0) {
            Toast.makeText(this, "O diário está vazio.", Toast.LENGTH_SHORT).show(); return
        }
        lista.remove(lista.length() - 1)
        prefs().edit().putString("corridas", lista.toString()).apply()
        Toast.makeText(this, "Última corrida apagada.", Toast.LENGTH_SHORT).show()
        mostrarHistorico()
    }

    private fun textoHistorico(): String {
        val lista = corridas()
        if (lista.length() == 0) return "Nenhuma corrida registrada ainda.\nPreencha os campos acima e toque em SALVAR CORRIDA."
        val sb = StringBuilder()
        var somaQuedaC = 0.0; var nC = 0
        for (i in lista.length() - 1 downTo 0) {
            val o = lista.getJSONObject(i)
            sb.appendLine("🔥 ${o.optString("data")}  Corrida ${o.optString("corrida").ifEmpty { "-" }}")
            if (o.optString("peso").isNotEmpty()) sb.appendLine("   Peso: ${o.optString("peso")} kg")
            for ((nome, chave) in listOf("C" to "c", "Si" to "si", "Mn" to "mn")) {
                val a = o.optString(chave + "antes"); val d = o.optString(chave + "depois")
                if (a.isNotEmpty() || d.isNotEmpty()) sb.appendLine("   $nome: $a% → $d%")
                val av = a.replace(",", ".").toDoubleOrNull()
                val dv = d.replace(",", ".").toDoubleOrNull()
                if (chave == "c" && av != null && dv != null) { somaQuedaC += av - dv; nC++ }
            }
            if (o.optString("adicoes").isNotEmpty()) sb.appendLine("   Adições: ${o.optString("adicoes")}")
            if (o.optString("obs").isNotEmpty()) sb.appendLine("   Obs: ${o.optString("obs")}")
            sb.appendLine()
        }
        sb.appendLine("📊 Total de corridas: ${lista.length()}")
        if (nC > 0) sb.appendLine("📉 Queda média do carbono: ${"%.3f".format(somaQuedaC / nC)}% por corrida")
        return sb.toString().trim()
    }

    private fun mostrarHistorico() { historico.text = textoHistorico() }

    private fun compartilhar() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Diário de Fundição — histórico")
            putExtra(Intent.EXTRA_TEXT, "📓 Diário de Fundição (Feito por Edinei)\n\n" + textoHistorico())
        }
        startActivity(Intent.createChooser(intent, "Compartilhar histórico"))
    }
}
