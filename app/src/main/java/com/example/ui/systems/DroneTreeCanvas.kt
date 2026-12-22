package com.example.ui.systems

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.systems.CompanionsSystem
import com.example.systems.DRONE_TREE
import com.example.systems.DroneTreeSystem
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.MiniNote
import com.example.ui.components.PillBadge
import com.example.ui.theme.AcidLime
import com.example.ui.theme.AshSlate
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.BrightSlate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedTeal
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PanelBg
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SoftCyan
import com.example.ui.theme.SpectralViolet
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.GameViewModel
import kotlin.math.hypot

private fun branchColor(branch: String): Color = when (branch) {
    "assault" -> AcidLime
    "aegis" -> ElectricCyan
    "neural" -> SpectralViolet
    else -> BoneWhite
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DroneTreeCanvas(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
    val allocated = s.companions.passives.toHashSet().apply { add("d_start") }
    var selectedId by remember { mutableStateOf("d_start") }
    var zoom by remember { mutableStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    val selectedNode = DRONE_TREE.nodeById[selectedId] ?: DRONE_TREE.nodeById.getValue("d_start")
    val isSelectedAllocated = selectedNode.id in allocated
    val pathUnlocked = DroneTreeSystem.isPathUnlocked(s, selectedNode.id)
    val canAfford = CompanionsSystem.canAfford(s, selectedNode.cost)
    val canAllocate = DroneTreeSystem.canAllocate(s, selectedNode.id)
    val activeMods = DroneTreeSystem.computeModifiers(s)
    val modTags = activeMods.summaryTags()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Branch Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("● ASSAULT", color = AcidLime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text("● AEGIS", color = ElectricCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text("● NEURAL", color = SpectralViolet, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }

        // Total active drone tree bonuses
        if (modTags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (tag in modTags) {
                    PillBadge(tag, status = true)
                }
            }
        } else {
            MiniNote("Tap a glowing node adjacent to Swarm Core to unlock permanent squad upgrades.")
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(VoidBlack, RoundedCornerShape(4.dp))
                .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                .testTag("drone_tree_canvas")
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, gesturePan, gestureZoom, _ ->
                        val nextZoom = (zoom * gestureZoom).coerceIn(0.8f, 3.5f)
                        val factor = nextZoom / zoom
                        pan = Offset(
                            centroid.x - (centroid.x - pan.x) * factor + gesturePan.x,
                            centroid.y - (centroid.y - pan.y) * factor + gesturePan.y
                        )
                        zoom = nextZoom
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val sx = size.width / 960f
                        val sy = size.height / 560f
                        val hitRadiusPx = 28.dp.toPx().toDouble()
                        val nearest = DRONE_TREE.nodes
                            .map { node ->
                                val x = node.x.toFloat() * sx * zoom + pan.x
                                val y = node.y.toFloat() * sy * zoom + pan.y
                                node to hypot((x - offset.x).toDouble(), (y - offset.y).toDouble())
                            }
                            .minByOrNull { it.second }
                        if (nearest != null && nearest.second <= hitRadiusPx) {
                            selectedId = nearest.first.id
                        }
                    }
                }
        ) {
            if (refreshVersion < 0L) return@Canvas
            clipRect {
                drawRect(VoidBlack)
                val sx = size.width / 960f
                val sy = size.height / 560f

                for ((a, b) in DRONE_TREE.edges) {
                    val na = DRONE_TREE.nodeById[a] ?: continue
                    val nb = DRONE_TREE.nodeById[b] ?: continue
                    val bothActive = a in allocated && b in allocated
                    val oneActive = a in allocated || b in allocated
                    val edgeColor = when {
                        bothActive -> branchColor(nb.branch)
                        oneActive -> branchColor(nb.branch).copy(alpha = 0.45f)
                        else -> BorderBlue
                    }
                    drawLine(
                        color = edgeColor,
                        start = Offset(na.x.toFloat() * sx * zoom + pan.x, na.y.toFloat() * sy * zoom + pan.y),
                        end = Offset(nb.x.toFloat() * sx * zoom + pan.x, nb.y.toFloat() * sy * zoom + pan.y),
                        strokeWidth = (if (bothActive) 2.8f else if (oneActive) 1.8f else 1.2f) * zoom.coerceAtLeast(0.8f)
                    )
                }

                for (node in DRONE_TREE.nodes) {
                    val isAlloc = node.id in allocated
                    val isSel = node.id == selectedId
                    val isAvail = !isAlloc && DRONE_TREE.adj[node.id].orEmpty().any { it in allocated }
                    val bCol = branchColor(node.branch)
                    val fill = when {
                        isAlloc -> bCol
                        isAvail -> bCol.copy(alpha = 0.28f)
                        node.type == "keystone" -> SpectralViolet.copy(alpha = 0.22f)
                        else -> AshSlate
                    }
                    val radius = when (node.type) {
                        "start" -> 12f
                        "keystone" -> 11f
                        "cluster" -> 8.5f
                        else -> 7f
                    }
                    val center = Offset(
                        node.x.toFloat() * sx * zoom + pan.x,
                        node.y.toFloat() * sy * zoom + pan.y
                    )
                    drawCircle(fill, radius = radius * zoom, center = center)
                    drawCircle(
                        color = when {
                            isSel -> BoneWhite
                            isAlloc -> bCol
                            isAvail -> bCol.copy(alpha = 0.85f)
                            else -> BrightSlate
                        },
                        radius = (radius + if (isSel) 4.5f else 1.6f) * zoom,
                        center = center,
                        style = Stroke(width = (if (isSel) 2.6f else 1.4f) * zoom.coerceAtLeast(0.8f))
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("VIEW ×${String.format("%.1f", zoom)} · drag/pinch", color = SoftCyan, fontSize = 10.sp)
            CyberButton("RESET VIEW") {
                zoom = 1f
                pan = Offset.Zero
            }
        }

        // Selected node inspector card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PanelBg, RoundedCornerShape(4.dp))
                .border(1.dp, if (canAllocate) branchColor(selectedNode.branch) else BorderBlue, RoundedCornerShape(4.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val branchLabel = selectedNode.branch.uppercase()
            Text(
                "${selectedNode.name} · $branchLabel · ${selectedNode.type.uppercase()}",
                color = if (selectedNode.branch == "core") NeonCyan else branchColor(selectedNode.branch),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            if (selectedNode.desc.isNotBlank()) {
                Text(selectedNode.desc, color = SoftCyan, fontSize = 10.sp)
            }
            val tags = selectedNode.mods.summaryTags()
            if (tags.isNotEmpty()) {
                Text(tags.joinToString(" · "), color = AcidLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            when {
                isSelectedAllocated -> MiniNote("UNLOCKED · active across all drones.")
                !pathUnlocked -> MiniNote("LOCKED PATH · unlock an adjacent node first. Cost: ${selectedNode.cost.format()}")
                canAllocate -> {
                    Text("Cost: ${selectedNode.cost.format()}", color = AcidLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    CyberButton(
                        text = "UNLOCK NODE (${selectedNode.cost.format()})",
                        tone = ButtonTone.GREEN,
                        modifier = Modifier.fillMaxWidth()
                    ) { vm.allocateDronePassive(selectedNode.id) }
                }
                !canAfford -> {
                    Text("Cost: ${selectedNode.cost.format()} (insufficient resources)", color = SignalRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    CyberButton(
                        text = "UNLOCK NODE",
                        tone = ButtonTone.DEFAULT,
                        enabled = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {}
                }
            }

            if (s.companions.passives.isNotEmpty()) {
                val refund = DroneTreeSystem.refundTotal(s)
                CyberButton(
                    text = "RESPEC MATRIX (REFUND 75%: ${refund.format()})",
                    tone = ButtonTone.GOLD,
                    modifier = Modifier.fillMaxWidth()
                ) { vm.refundDroneTree() }
            }
        }
    }
}
