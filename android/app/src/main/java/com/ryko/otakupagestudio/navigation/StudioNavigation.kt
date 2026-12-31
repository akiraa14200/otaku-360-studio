package com.ryko.otakupagestudio.navigation
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.ryko.otakupagestudio.ui.screens.StudioEditorScreen
import com.ryko.otakupagestudio.ui.screens.StudioHomeScreen\nimport com.ryko.otakupagestudio.ui.screens.SourceScreen
private data class Destination(val route:String,val label:String,val icon:androidx.compose.ui.graphics.vector.ImageVector)
private val destinations=listOf(Destination("daily","Daily",Icons.Default.EditNote),Destination("weekly","Weekly",Icons.Default.ViewWeek),Destination("cover","Cover",Icons.Default.MenuBook),Destination("source","Source",Icons.Default.Explore),Destination("assets","Assets",Icons.Default.Collections),Destination("settings","Settings",Icons.Default.Settings))
@Composable fun StudioNavigation(){
 val nav=rememberNavController()
 val entry by nav.currentBackStackEntryAsState()
 val current=entry?.destination
 val editorOpen=current?.route?.startsWith("studio-editor/")==true || current?.route?.startsWith("daily-editor/")==true
 Scaffold(bottomBar={if(!editorOpen)NavigationBar{destinations.forEach{d->NavigationBarItem(selected=current?.hierarchy?.any{it.route==d.route}==true,onClick={nav.navigate(d.route){popUpTo(nav.graph.startDestinationId){saveState=true};launchSingleTop=true;restoreState=true}},icon={Icon(d.icon,d.label)},label={Text(d.label)})}}}){padding->
  NavHost(navController=nav,startDestination="daily",modifier=Modifier.padding(padding)){
   destinations.forEach{d->composable(d.route){if(d.route=="source"){SourceScreen{ id->nav.navigate("studio-editor/"+id) }}else{val title=when(d.route){"daily"->"Daily Studio";"weekly"->"Weekly Studio";"cover"->"Cover Studio";else->d.label};StudioHomeScreen(title,d.route){id->nav.navigate("studio-editor/"+id)}}}}
   composable("studio-editor/{projectId}",arguments=listOf(navArgument("projectId"){type=NavType.StringType})){e->StudioEditorScreen(e.arguments?.getString("projectId").orEmpty()){nav.popBackStack()}}
  }
 }
}
