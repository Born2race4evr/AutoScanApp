package com.example.autoscanapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autoscanapp.AlphaBlockchainManager
import com.example.autoscanapp.data.SupabaseClient
import com.example.autoscanapp.data.Transaccion
import com.example.autoscanapp.data.Usuario
import com.example.autoscanapp.ui.components.EstadoBanner
import com.example.autoscanapp.ui.components.profile.ProfileActivosCard
import com.example.autoscanapp.ui.components.profile.ProfileGarajeCard
import com.example.autoscanapp.ui.components.profile.ProfileHeaderCard
import io.github.jan.supabase.postgrest.from

@Composable
fun ProfileScreen(
    usuario: Usuario,
    onUsuarioActualizado: (Usuario) -> Unit,
    onIrACartera: () -> Unit,
    onCerrarSesion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val userWallet = remember(usuario.id) {
        AlphaBlockchainManager.getOrCreateUserWallet(context, usuario.id)
    }

    var totalPedidos by remember { mutableIntStateOf(0) }
    var mensajeFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    // Sincroniza el contador real de pedidos realizados desde Supabase
    LaunchedEffect(usuario.id) {
        if (usuario.id.isNotBlank()) {
            runCatching {
                val movimientos = SupabaseClient.client
                    .from("transacciones")
                    .select { filter { eq("usuario_id", usuario.id) } }
                    .decodeList<Transaccion>()
                totalPedidos = movimientos.count { it.tipoMovimiento == "COMPRA" }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Identidad del conductor y métricas rápidas
        ProfileHeaderCard(
            usuario = usuario,
            totalPedidos = totalPedidos
        )

        // 2. Activos en cuenta ($ALPHA + dirección Ethereum Sepolia)
        ProfileActivosCard(
            saldo = usuario.saldo,
            walletAddress = userWallet.address,
            onCopiarWallet = {
                clipboardManager.setText(AnnotatedString(userWallet.address))
                mensajeFeedback = "Dirección wallet copiada al portapapeles" to true
            },
            onIrACartera = onIrACartera
        )

        // 3. Vehículo registrado y edición de perfil
        ProfileGarajeCard(
            usuario = usuario,
            onUsuarioActualizado = onUsuarioActualizado,
            onFeedback = { texto, esExito -> mensajeFeedback = texto to esExito }
        )

        EstadoBanner(estado = mensajeFeedback)

        // 4. Pie de pantalla: centro de ayuda, cierre de sesión y versión
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable {
                    mensajeFeedback = "Garantía AutoScan activa en todos tus escaneos y compras." to true
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.SupportAgent,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "CENTRO DE AYUDA & GARANTÍA AUTOSCAN",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onCerrarSesion,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CERRAR SESIÓN",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "AutoScan v2.4.1 (Build 8904) • Sepolia Hub",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
            )
        }
    }
}