package com.abdulraheem.ludoarena.ui.screens
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.abdulraheem.ludoarena.engine.*
@Composable fun PlayScreen() {
    val engine= remember{LudoEngine()}
    var state by remember{mutableStateOf(engine.newGame())}
    Column(Modifier.fillMaxSize().padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text("CLASSIC LUDO",style=MaterialTheme.typography.headlineSmall)
        Text(state.winnerId?.let{ id->"${state.players.first{it.player.id==id}.player.name} wins!"}?: "${state.currentPlayer.player.name}'s turn",style=MaterialTheme.typography.titleLarge)
        LudoBoard(state,Modifier.fillMaxWidth().weight(1f))
        Card(Modifier.fillMaxWidth()){Column(Modifier.padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(state.message)
            if(state.winnerId==null&&state.diceValue==null)Button(onClick={state=engine.roll(state)}){Text("Roll dice 🎲")}
            state.diceValue?.let{Text("Dice: $it",style=MaterialTheme.typography.headlineMedium)}
            val legal=engine.legalTokenIds(state)
            if(legal.isNotEmpty()){Text("Choose a token to move");Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){legal.forEach{id->Button(onClick={state=engine.move(state,id)}){Text("Token ${id.substringAfterLast('_').toInt()+1}")}}}}
            if(state.winnerId!=null)Button(onClick={state=engine.newGame()}){Text("New game")}
            Text("Turn ${state.turnNumber} · ${state.players.size} players",style=MaterialTheme.typography.labelSmall)
        }}
    }
}
@Composable private fun LudoBoard(state:LudoState,modifier:Modifier=Modifier) {
    val colors=listOf(Color(0xFFE85B65),Color(0xFF35B879),Color(0xFFF2C94C),Color(0xFF5687F5))
    Canvas(modifier) {
        val side=size.minDimension;val center=Offset(size.width/2,size.height/2);val radius=side*.39f
        drawCircle(Color(0xFF77758A).copy(alpha=.12f),radius=radius*1.16f,center=center)
        drawCircle(Color(0xFF77758A).copy(alpha=.12f),radius=radius*.78f,center=center)
        for(i in 0 until 52){val a=Math.toRadians(i*360.0/52.0-90.0);val p=Offset(center.x+kotlin.math.cos(a).toFloat()*radius,center.y+kotlin.math.sin(a).toFloat()*radius);drawCircle(if(i%13==0)Color(0xFFB7A5FF) else Color(0xFF9A98A8).copy(alpha=.35f),side*.014f,p)}
        state.players.forEachIndexed{pi,player->player.tokens.forEachIndexed{ti,token->
            val point=if(token.isInYard){val a=Math.toRadians((pi*90+ti*18-45).toDouble());Offset(center.x+kotlin.math.cos(a).toFloat()*radius*1.48f,center.y+kotlin.math.sin(a).toFloat()*radius*1.48f)}
            else if(token.progress>=52){val a=Math.toRadians((pi*90+(token.progress-52)*8-45).toDouble());Offset(center.x+kotlin.math.cos(a).toFloat()*radius*.35f,center.y+kotlin.math.sin(a).toFloat()*radius*.35f)}
            else{val a=Math.toRadians(((player.player.color.startIndex+token.progress)*360.0/52.0)-90.0);Offset(center.x+kotlin.math.cos(a).toFloat()*radius,center.y+kotlin.math.sin(a).toFloat()*radius)}
            drawCircle(Color.Black.copy(alpha=.2f),side*.027f,Offset(point.x,point.y+side*.006f));drawCircle(colors[pi],side*.024f,point);drawCircle(Color.White.copy(alpha=.8f),side*.008f,Offset(point.x-side*.008f,point.y-side*.008f))
        }}
        drawCircle(Color(0xFFB7A5FF),side*.045f,center)
    }
}
