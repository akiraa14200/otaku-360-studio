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
import com.ryko.otakupagestudio.ui.screens.DailyEditorScreen
import com.ryko.otakupagestudio.ui.screens.StudioHomeScreen

private data class Dest(val route:String,val label:String,val icon:androidx.compose.ui.graphics.vector.ImageVector)
private val destinations=listOf(Dest("daily","Daily",Icons.Default.EditNote),Dest("weekly","Weekly",Icons.Default.ViewWeek),Dest("cover","Cover",Icons.Default.MenuBook),Dest("source","Source",Icons.Default.Explore),Dest("assets","Assets",Icons.Default.Collections),Dest("settings","Settings",Icons.Default.Settings))
@Composable fun StudioNavigation(){val nav=rememberNavController();val entry by nav.currentBackStackEntryAsState();val current=entry?.destination;val editor=current?.route?.startsWith("daily-editor/")==true
 Scaffold(bottomBar={if(!editor)NavigationBar{destinations.forEach{d->NavigationBarItem(selected=current?.hierarchy?.any{it.route==d.route}==true,onClick={nav.navigate(d.route){popUpTo(nav.graph.startDestinationId){saveState=true};launchSingleTop=true;restoreState=true}},icon={Icon(d.icon,d.label)},label={Text(d.label)})}}}){pad->NavHost(navController=nav,startDestination="daily",modifier=Modifier.padding(pad)){destinations.forEach{d->composable(d.route){StudioHomeScreen(when(d.route){"daily"->"Daily Studio";"weekly"->"Weekly Studio";"cover"->"Cover Studio";else->d.label},d.route){id->if(d.route=="daily")nav.navigate("daily-editor/"+id)}}};composable("daily-editor/{projectId}",arguments=listOf(navArgument("projectId"){type=NavType.StringType})){e->DailyEditorScreen(e.arguments?.getString("projectId").orEmpty()){nav.popBackStack()}}}}
}
