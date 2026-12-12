package com.example.autoscanapp.data

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

object SupabaseClient {
    // Cliente singleton de Supabase configurado con Postgrest
    val client = createSupabaseClient(
        supabaseUrl = "https://ifyiuaztipxvxbhwrkiy.supabase.co",
        supabaseKey = "sb_publishable_wvsYA2ITQmDaHH6zwjxvYQ_9wu4vDxT"
    ) {
        install(Postgrest)
    }
}