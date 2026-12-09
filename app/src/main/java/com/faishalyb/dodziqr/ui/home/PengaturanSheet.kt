package com.faishalyb.dodziqr.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.data.Tema
import com.faishalyb.dodziqr.ui.components.BarisKartu
import com.faishalyb.dodziqr.ui.components.IkonKotak
import com.faishalyb.dodziqr.ui.components.Ikon
import com.faishalyb.dodziqr.ui.components.JarakLayar
import com.faishalyb.dodziqr.ui.components.Kartu
import com.faishalyb.dodziqr.ui.components.PemisahBaris

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PengaturanSheet(tema: Tema, onPilihTema: (Tema) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.padding(horizontal = JarakLayar)) {
            Text("Tampilan", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            Text(
                "Tema",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
            )
            Kartu(Modifier.selectableGroup(), padding = 0.dp) {
                Tema.entries.forEachIndexed { i, t ->
                    if (i > 0) PemisahBaris()
                    val dipilih = t == tema
                    BarisKartu(
                        Modifier.selectable(
                            selected = dipilih,
                            onClick = { onPilihTema(t) },
                            role = Role.RadioButton,
                        ),
                    ) {
                        IkonKotak(
                            when (t) {
                                Tema.SISTEM -> Ikon.Sistem
                                Tema.TERANG -> Ikon.Siang
                                Tema.GELAP -> Ikon.Malam
                            },
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                t.keterangan,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (dipilih) {
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Filled.Check, contentDescription = "Dipilih", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}
