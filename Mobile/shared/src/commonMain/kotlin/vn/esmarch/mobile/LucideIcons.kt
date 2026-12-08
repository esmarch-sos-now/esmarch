package vn.esmarch.mobile

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/*
 * Lucide icons (https://lucide.dev, ISC license), the icon set of the web front-end (lucide-react).
 * Generated from lucide-static v1.66.0: every SVG element is converted to path data and drawn as a
 * 24x24 stroked vector (stroke 2, round caps and joins, no fill). The stroke is black so `Icon` tint applies.
 */
object Lucide {
    val Activity: ImageVector by lazy { lucide("Activity", *LucidePaths.Activity) }
    val Ambulance: ImageVector by lazy { lucide("Ambulance", *LucidePaths.Ambulance) }
    val ArrowDown: ImageVector by lazy { lucide("ArrowDown", *LucidePaths.ArrowDown) }
    val ArrowLeft: ImageVector by lazy { lucide("ArrowLeft", *LucidePaths.ArrowLeft) }
    val ArrowRight: ImageVector by lazy { lucide("ArrowRight", *LucidePaths.ArrowRight) }
    val ArrowUp: ImageVector by lazy { lucide("ArrowUp", *LucidePaths.ArrowUp) }
    val Award: ImageVector by lazy { lucide("Award", *LucidePaths.Award) }
    val Bell: ImageVector by lazy { lucide("Bell", *LucidePaths.Bell) }
    val Bike: ImageVector by lazy { lucide("Bike", *LucidePaths.Bike) }
    val Bone: ImageVector by lazy { lucide("Bone", *LucidePaths.Bone) }
    val BookOpenCheck: ImageVector by lazy { lucide("BookOpenCheck", *LucidePaths.BookOpenCheck) }
    val BookOpen: ImageVector by lazy { lucide("BookOpen", *LucidePaths.BookOpen) }
    val BriefcaseMedical: ImageVector by lazy { lucide("BriefcaseMedical", *LucidePaths.BriefcaseMedical) }
    val Camera: ImageVector by lazy { lucide("Camera", *LucidePaths.Camera) }
    val Car: ImageVector by lazy { lucide("Car", *LucidePaths.Car) }
    val Check: ImageVector by lazy { lucide("Check", *LucidePaths.Check) }
    val ChevronDown: ImageVector by lazy { lucide("ChevronDown", *LucidePaths.ChevronDown) }
    val ChevronLeft: ImageVector by lazy { lucide("ChevronLeft", *LucidePaths.ChevronLeft) }
    val ChevronRight: ImageVector by lazy { lucide("ChevronRight", *LucidePaths.ChevronRight) }
    val ChevronUp: ImageVector by lazy { lucide("ChevronUp", *LucidePaths.ChevronUp) }
    val CircleAlert: ImageVector by lazy { lucide("CircleAlert", *LucidePaths.CircleAlert) }
    val CircleCheck: ImageVector by lazy { lucide("CircleCheck", *LucidePaths.CircleCheck) }
    val CircleHelp: ImageVector by lazy { lucide("CircleHelp", *LucidePaths.CircleHelp) }
    val CirclePause: ImageVector by lazy { lucide("CirclePause", *LucidePaths.CirclePause) }
    val CirclePlay: ImageVector by lazy { lucide("CirclePlay", *LucidePaths.CirclePlay) }
    val CircleX: ImageVector by lazy { lucide("CircleX", *LucidePaths.CircleX) }
    val Clock3: ImageVector by lazy { lucide("Clock3", *LucidePaths.Clock3) }
    val Clock: ImageVector by lazy { lucide("Clock", *LucidePaths.Clock) }
    val Copy: ImageVector by lazy { lucide("Copy", *LucidePaths.Copy) }
    val Droplet: ImageVector by lazy { lucide("Droplet", *LucidePaths.Droplet) }
    val Ellipsis: ImageVector by lazy { lucide("Ellipsis", *LucidePaths.Ellipsis) }
    val ExternalLink: ImageVector by lazy { lucide("ExternalLink", *LucidePaths.ExternalLink) }
    val EyeOff: ImageVector by lazy { lucide("EyeOff", *LucidePaths.EyeOff) }
    val Eye: ImageVector by lazy { lucide("Eye", *LucidePaths.Eye) }
    val Flame: ImageVector by lazy { lucide("Flame", *LucidePaths.Flame) }
    val GraduationCap: ImageVector by lazy { lucide("GraduationCap", *LucidePaths.GraduationCap) }
    val HandHeart: ImageVector by lazy { lucide("HandHeart", *LucidePaths.HandHeart) }
    val HeartHandshake: ImageVector by lazy { lucide("HeartHandshake", *LucidePaths.HeartHandshake) }
    val HeartPulse: ImageVector by lazy { lucide("HeartPulse", *LucidePaths.HeartPulse) }
    val Heart: ImageVector by lazy { lucide("Heart", *LucidePaths.Heart) }
    val History: ImageVector by lazy { lucide("History", *LucidePaths.History) }
    val Hospital: ImageVector by lazy { lucide("Hospital", *LucidePaths.Hospital) }
    val Hourglass: ImageVector by lazy { lucide("Hourglass", *LucidePaths.Hourglass) }
    val House: ImageVector by lazy { lucide("House", *LucidePaths.House) }
    val ImagePlus: ImageVector by lazy { lucide("ImagePlus", *LucidePaths.ImagePlus) }
    val Image: ImageVector by lazy { lucide("Image", *LucidePaths.Image) }
    val Info: ImageVector by lazy { lucide("Info", *LucidePaths.Info) }
    val Keyboard: ImageVector by lazy { lucide("Keyboard", *LucidePaths.Keyboard) }
    val Languages: ImageVector by lazy { lucide("Languages", *LucidePaths.Languages) }
    val Layers: ImageVector by lazy { lucide("Layers", *LucidePaths.Layers) }
    val Lightbulb: ImageVector by lazy { lucide("Lightbulb", *LucidePaths.Lightbulb) }
    val LoaderCircle: ImageVector by lazy { lucide("LoaderCircle", *LucidePaths.LoaderCircle) }
    val LocateFixed: ImageVector by lazy { lucide("LocateFixed", *LucidePaths.LocateFixed) }
    val LockOpen: ImageVector by lazy { lucide("LockOpen", *LucidePaths.LockOpen) }
    val Lock: ImageVector by lazy { lucide("Lock", *LucidePaths.Lock) }
    val LogIn: ImageVector by lazy { lucide("LogIn", *LucidePaths.LogIn) }
    val LogOut: ImageVector by lazy { lucide("LogOut", *LucidePaths.LogOut) }
    val Mail: ImageVector by lazy { lucide("Mail", *LucidePaths.Mail) }
    val MapPin: ImageVector by lazy { lucide("MapPin", *LucidePaths.MapPin) }
    val Maximize2: ImageVector by lazy { lucide("Maximize2", *LucidePaths.Maximize2) }
    val Menu: ImageVector by lazy { lucide("Menu", *LucidePaths.Menu) }
    val MicOff: ImageVector by lazy { lucide("MicOff", *LucidePaths.MicOff) }
    val Mic: ImageVector by lazy { lucide("Mic", *LucidePaths.Mic) }
    val Minus: ImageVector by lazy { lucide("Minus", *LucidePaths.Minus) }
    val MonitorSmartphone: ImageVector by lazy { lucide("MonitorSmartphone", *LucidePaths.MonitorSmartphone) }
    val Navigation: ImageVector by lazy { lucide("Navigation", *LucidePaths.Navigation) }
    val PartyPopper: ImageVector by lazy { lucide("PartyPopper", *LucidePaths.PartyPopper) }
    val Pause: ImageVector by lazy { lucide("Pause", *LucidePaths.Pause) }
    val PhoneCall: ImageVector by lazy { lucide("PhoneCall", *LucidePaths.PhoneCall) }
    val PhoneOff: ImageVector by lazy { lucide("PhoneOff", *LucidePaths.PhoneOff) }
    val Phone: ImageVector by lazy { lucide("Phone", *LucidePaths.Phone) }
    val Play: ImageVector by lazy { lucide("Play", *LucidePaths.Play) }
    val Plus: ImageVector by lazy { lucide("Plus", *LucidePaths.Plus) }
    val Power: ImageVector by lazy { lucide("Power", *LucidePaths.Power) }
    val Radio: ImageVector by lazy { lucide("Radio", *LucidePaths.Radio) }
    val RefreshCw: ImageVector by lazy { lucide("RefreshCw", *LucidePaths.RefreshCw) }
    val RotateCcw: ImageVector by lazy { lucide("RotateCcw", *LucidePaths.RotateCcw) }
    val ScanFace: ImageVector by lazy { lucide("ScanFace", *LucidePaths.ScanFace) }
    val Search: ImageVector by lazy { lucide("Search", *LucidePaths.Search) }
    val Send: ImageVector by lazy { lucide("Send", *LucidePaths.Send) }
    val Settings: ImageVector by lazy { lucide("Settings", *LucidePaths.Settings) }
    val Share2: ImageVector by lazy { lucide("Share2", *LucidePaths.Share2) }
    val ShieldAlert: ImageVector by lazy { lucide("ShieldAlert", *LucidePaths.ShieldAlert) }
    val ShieldCheck: ImageVector by lazy { lucide("ShieldCheck", *LucidePaths.ShieldCheck) }
    val Shield: ImageVector by lazy { lucide("Shield", *LucidePaths.Shield) }
    val Siren: ImageVector by lazy { lucide("Siren", *LucidePaths.Siren) }
    val Smartphone: ImageVector by lazy { lucide("Smartphone", *LucidePaths.Smartphone) }
    val Square: ImageVector by lazy { lucide("Square", *LucidePaths.Square) }
    val Star: ImageVector by lazy { lucide("Star", *LucidePaths.Star) }
    val Timer: ImageVector by lazy { lucide("Timer", *LucidePaths.Timer) }
    val Trash2: ImageVector by lazy { lucide("Trash2", *LucidePaths.Trash2) }
    val TriangleAlert: ImageVector by lazy { lucide("TriangleAlert", *LucidePaths.TriangleAlert) }
    val Trophy: ImageVector by lazy { lucide("Trophy", *LucidePaths.Trophy) }
    val Type: ImageVector by lazy { lucide("Type", *LucidePaths.Type) }
    val UserPlus: ImageVector by lazy { lucide("UserPlus", *LucidePaths.UserPlus) }
    val UserRound: ImageVector by lazy { lucide("UserRound", *LucidePaths.UserRound) }
    val UserX: ImageVector by lazy { lucide("UserX", *LucidePaths.UserX) }
    val UsersRound: ImageVector by lazy { lucide("UsersRound", *LucidePaths.UsersRound) }
    val Users: ImageVector by lazy { lucide("Users", *LucidePaths.Users) }
    val Video: ImageVector by lazy { lucide("Video", *LucidePaths.Video) }
    val Volume2: ImageVector by lazy { lucide("Volume2", *LucidePaths.Volume2) }
    val VolumeX: ImageVector by lazy { lucide("VolumeX", *LucidePaths.VolumeX) }
    val Watch: ImageVector by lazy { lucide("Watch", *LucidePaths.Watch) }
    val Wind: ImageVector by lazy { lucide("Wind", *LucidePaths.Wind) }
    val X: ImageVector by lazy { lucide("X", *LucidePaths.X) }
}

/** Raw SVG path data of each [Lucide] icon, for building variants with another stroke width via [lucide]. */
object LucidePaths {
    val Activity = arrayOf("M22 12h-2.48a2 2 0 0 0-1.93 1.46l-2.35 8.36a.25.25 0 0 1-.48 0L9.24 2.18a.25.25 0 0 0-.48 0l-2.35 8.36A2 2 0 0 1 4.49 12H2")
    val Ambulance = arrayOf("M10 10H6", "M14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11a1 1 0 0 0 1 1h2", "M19 18h2a1 1 0 0 0 1-1v-3.28a1 1 0 0 0-.684-.948l-1.923-.641a1 1 0 0 1-.578-.502l-1.539-3.076A1 1 0 0 0 16.382 8H14", "M8 8v4", "M9 18h6", "M15 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M5 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0")
    val ArrowDown = arrayOf("M12 5v14", "m19 12-7 7-7-7")
    val ArrowLeft = arrayOf("m12 19-7-7 7-7", "M19 12H5")
    val ArrowRight = arrayOf("M5 12h14", "m12 5 7 7-7 7")
    val ArrowUp = arrayOf("m5 12 7-7 7 7", "M12 19V5")
    val Award = arrayOf("m15.477 12.89 1.515 8.526a.5.5 0 0 1-.81.47l-3.58-2.687a1 1 0 0 0-1.197 0l-3.586 2.686a.5.5 0 0 1-.81-.469l1.514-8.526", "M6 8a6 6 0 1 0 12 0a6 6 0 1 0 -12 0")
    val Bell = arrayOf("M10.268 21a2 2 0 0 0 3.464 0", "M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326")
    val Bike = arrayOf("M15 17.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0", "M2 17.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0", "M14 5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M12 17.5V14l-3-3 4-3 2 3h2")
    val Bone = arrayOf("M17 10c.7-.7 1.69 0 2.5 0a2.5 2.5 0 1 0 0-5 .5.5 0 0 1-.5-.5 2.5 2.5 0 1 0-5 0c0 .81.7 1.8 0 2.5l-7 7c-.7.7-1.69 0-2.5 0a2.5 2.5 0 0 0 0 5c.28 0 .5.22.5.5a2.5 2.5 0 1 0 5 0c0-.81-.7-1.8 0-2.5Z")
    val BookOpenCheck = arrayOf("M12 5v16", "m16 12 2 2 4-4", "M22 6V5a2 2 0 00-1.999-2L16 3.002A5 5 0 0012 5a5 5 0 00-4-2H4a2 2 0 00-2 2v12a2 2 0 001.999 2H8a5 5 0 014 2 5 5 0 014-2h4.001A2 2 0 0022 17v-1.344")
    val BookOpen = arrayOf("M12 5v16", "M20.001 19A2 2 0 0022 17V5a2 2 0 00-1.999-2L16 3.002A5 5 0 0012 5a5 5 0 00-4-2H4a2 2 0 00-2 2v12a2 2 0 001.999 2H8a5 5 0 014 2 5 5 0 014-2z")
    val BriefcaseMedical = arrayOf("M12 11v4", "M14 13h-4", "M16 6V4a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v2", "M18 6v14", "M6 6v14", "M4 6h16a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2Z")
    val Camera = arrayOf("M13.997 4a2 2 0 0 1 1.76 1.05l.486.9A2 2 0 0 0 18.003 7H20a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2h1.997a2 2 0 0 0 1.759-1.048l.489-.904A2 2 0 0 1 10.004 4z", "M9 13a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
    val Car = arrayOf("M19 17h2c.6 0 1-.4 1-1v-3c0-.9-.7-1.7-1.5-1.9C18.7 10.6 16 10 16 10s-1.3-1.4-2.2-2.3c-.5-.4-1.1-.7-1.8-.7H5c-.6 0-1.1.4-1.4.9l-1.4 2.9A3.7 3.7 0 0 0 2 12v4c0 .6.4 1 1 1h2", "M5 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M9 17h6", "M15 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0")
    val Check = arrayOf("M20 6 9 17l-5-5")
    val ChevronDown = arrayOf("m6 9 6 6 6-6")
    val ChevronLeft = arrayOf("m15 18-6-6 6-6")
    val ChevronRight = arrayOf("m9 18 6-6-6-6")
    val ChevronUp = arrayOf("m18 15-6-6-6 6")
    val CircleAlert = arrayOf("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0", "M12 8L12 12", "M12 16L12.01 16")
    val CircleCheck = arrayOf("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0", "m16 9-5.5 5.5L8 12")
    val CircleHelp = arrayOf("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0", "M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3", "M12 17h.01")
    val CirclePause = arrayOf("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0", "M10 15L10 9", "M14 15L14 9")
    val CirclePlay = arrayOf("M9 9.003a1 1 0 0 1 1.517-.859l4.997 2.997a1 1 0 0 1 0 1.718l-4.997 2.997A1 1 0 0 1 9 14.996z", "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0")
    val CircleX = arrayOf("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0", "m15 9-6 6", "m9 9 6 6")
    val Clock3 = arrayOf("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0", "M12 6v6h4")
    val Clock = arrayOf("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0", "M12 6v6l4 2")
    val Copy = arrayOf("M10 8h10a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2Z", "M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2")
    val Droplet = arrayOf("M12 22a7 7 0 0 0 7-7c0-2-1-3.9-3-5.5s-3.5-4-4-6.5c-.5 2.5-2 4.9-4 6.5C6 11.1 5 13 5 15a7 7 0 0 0 7 7z")
    val Ellipsis = arrayOf("M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M18 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M4 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0")
    val ExternalLink = arrayOf("M15 3h6v6", "M10 14 21 3", "M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6")
    val EyeOff = arrayOf("M10.733 5.076a10.744 10.744 0 0 1 11.205 6.575 1 1 0 0 1 0 .696 10.747 10.747 0 0 1-1.444 2.49", "M14.084 14.158a3 3 0 0 1-4.242-4.242", "M17.479 17.499a10.75 10.75 0 0 1-15.417-5.151 1 1 0 0 1 0-.696 10.75 10.75 0 0 1 4.446-5.143", "m2 2 20 20")
    val Eye = arrayOf("M2.062 12.348a1 1 0 0 1 0-.696 10.75 10.75 0 0 1 19.876 0 1 1 0 0 1 0 .696 10.75 10.75 0 0 1-19.876 0", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
    val Flame = arrayOf("M12 3q1 4 4 6.5t3 5.5a1 1 0 0 1-14 0 5 5 0 0 1 1-3 1 1 0 0 0 5 0c0-2-1.5-3-1.5-5q0-2 2.5-4")
    val GraduationCap = arrayOf("M21.42 10.922a1 1 0 0 0-.019-1.838L12.83 5.18a2 2 0 0 0-1.66 0L2.6 9.08a1 1 0 0 0 0 1.832l8.57 3.908a2 2 0 0 0 1.66 0z", "M22 10v6", "M6 12.5V16a6 3 0 0 0 12 0v-3.5")
    val HandHeart = arrayOf("M11 14h2a2 2 0 0 0 0-4h-3c-.6 0-1.1.2-1.4.6L3 16", "m14.45 13.39 5.05-4.694C20.196 8 21 6.85 21 5.75a2.75 2.75 0 0 0-4.797-1.837.276.276 0 0 1-.406 0A2.75 2.75 0 0 0 11 5.75c0 1.2.802 2.248 1.5 2.946L16 11.95", "m2 15 6 6", "m7 20 1.6-1.4c.3-.4.8-.6 1.4-.6h4c1.1 0 2.1-.4 2.8-1.2l4.6-4.4a1 1 0 0 0-2.75-2.91")
    val HeartHandshake = arrayOf("M19.414 14.414C21 12.828 22 11.5 22 9.5a5.5 5.5 0 0 0-9.591-3.676.6.6 0 0 1-.818.001A5.5 5.5 0 0 0 2 9.5c0 2.3 1.5 4 3 5.5l5.535 5.362a2 2 0 0 0 2.879.052 2.12 2.12 0 0 0-.004-3 2.124 2.124 0 1 0 3-3 2.124 2.124 0 0 0 3.004 0 2 2 0 0 0 0-2.828l-1.881-1.882a2.41 2.41 0 0 0-3.409 0l-1.71 1.71a2 2 0 0 1-2.828 0 2 2 0 0 1 0-2.828l2.823-2.762")
    val HeartPulse = arrayOf("M2 9.5a5.5 5.5 0 0 1 9.591-3.676.56.56 0 0 0 .818 0A5.49 5.49 0 0 1 22 9.5c0 2.29-1.5 4-3 5.5l-5.492 5.313a2 2 0 0 1-3 .019L5 15c-1.5-1.5-3-3.2-3-5.5", "M3.22 13H9.5l.5-1 2 4.5 2-7 1.5 3.5h5.27")
    val Heart = arrayOf("M2 9.5a5.5 5.5 0 0 1 9.591-3.676.56.56 0 0 0 .818 0A5.49 5.49 0 0 1 22 9.5c0 2.29-1.5 4-3 5.5l-5.492 5.313a2 2 0 0 1-3 .019L5 15c-1.5-1.5-3-3.2-3-5.5")
    val History = arrayOf("M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8", "M3 3v5h5", "M12 7v5l4 2")
    val Hospital = arrayOf("M12 7v4", "M14 21v-3a2 2 0 0 0-4 0v3", "M14 9h-4", "M18 11h2a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2v-9a2 2 0 0 1 2-2h2", "M18 21V5a2 2 0 0 0-2-2H8a2 2 0 0 0-2 2v16")
    val Hourglass = arrayOf("M5 22h14", "M5 2h14", "M17 22v-4.172a2 2 0 0 0-.586-1.414L12 12l-4.414 4.414A2 2 0 0 0 7 17.828V22", "M7 2v4.172a2 2 0 0 0 .586 1.414L12 12l4.414-4.414A2 2 0 0 0 17 6.172V2")
    val House = arrayOf("M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8", "M3 10a2 2 0 0 1 .709-1.528l7-6a2 2 0 0 1 2.582 0l7 6A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")
    val ImagePlus = arrayOf("M16 5h6", "M19 2v6", "M21 11.5V19a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h7.5", "m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21", "M7 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0")
    val Image = arrayOf("M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2Z", "M7 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21")
    val Info = arrayOf("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0", "M12 16v-4", "M12 8h.01")
    val Keyboard = arrayOf("M10 8h.01", "M12 12h.01", "M14 8h.01", "M16 12h.01", "M18 8h.01", "M6 8h.01", "M7 16h10", "M8 12h.01", "M4 4h16a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2Z")
    val Languages = arrayOf("m5 8 6 6", "m4 14 6-6 2-3", "M2 5h12", "M7 2h1", "m22 22-5-10-5 10", "M14 18h6")
    val Layers = arrayOf("M12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83z", "M2 12a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 12", "M2 17a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 17")
    val Lightbulb = arrayOf("M15 14c.2-1 .7-1.7 1.5-2.5 1-.9 1.5-2.2 1.5-3.5A6 6 0 0 0 6 8c0 1 .2 2.2 1.5 3.5.7.7 1.3 1.5 1.5 2.5", "M9 18h6", "M10 22h4")
    val LoaderCircle = arrayOf("M21 12a9 9 0 1 1-6.219-8.56")
    val LocateFixed = arrayOf("M2 12L5 12", "M19 12L22 12", "M12 2L12 5", "M12 19L12 22", "M5 12a7 7 0 1 0 14 0a7 7 0 1 0 -14 0", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
    val LockOpen = arrayOf("M5 11h14a2 2 0 0 1 2 2v7a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-7a2 2 0 0 1 2 -2Z", "M7 11V7a5 5 0 0 1 9.9-1")
    val Lock = arrayOf("M5 11h14a2 2 0 0 1 2 2v7a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-7a2 2 0 0 1 2 -2Z", "M7 11V7a5 5 0 0 1 10 0v4")
    val LogIn = arrayOf("m10 17 5-5-5-5", "M15 12H3", "M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4")
    val LogOut = arrayOf("m16 17 5-5-5-5", "M21 12H9", "M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4")
    val Mail = arrayOf("m22 7-8.991 5.727a2 2 0 0 1-2.009 0L2 7", "M4 4h16a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2Z")
    val MapPin = arrayOf("M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0", "M9 10a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
    val Maximize2 = arrayOf("M15 3h6v6", "m21 3-7 7", "m3 21 7-7", "M9 21H3v-6")
    val Menu = arrayOf("M4 5h16", "M4 12h16", "M4 19h16")
    val MicOff = arrayOf("M12 19v3", "M15 9.34V5a3 3 0 0 0-5.68-1.33", "M16.95 16.95A7 7 0 0 1 5 12v-2", "M18.89 13.23A7 7 0 0 0 19 12v-2", "m2 2 20 20", "M9 9v3a3 3 0 0 0 5.12 2.12")
    val Mic = arrayOf("M12 19v3", "M19 10v2a7 7 0 0 1-14 0v-2", "M12 2h0a3 3 0 0 1 3 3v7a3 3 0 0 1 -3 3h0a3 3 0 0 1 -3 -3v-7a3 3 0 0 1 3 -3Z")
    val Minus = arrayOf("M5 12h14")
    val MonitorSmartphone = arrayOf("M18 8V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v7a2 2 0 0 0 2 2h8", "M10 19v-3.96 3.15", "M7 19h5", "M18 12h2a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2h-2a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2Z")
    val Navigation = arrayOf("M3 11L22 2L13 21L11 13L3 11Z")
    val PartyPopper = arrayOf("M5.8 11.3 2 22l10.7-3.79", "M4 3h.01", "M22 8h.01", "M15 2h.01", "M22 20h.01", "m22 2-2.24.75a2.9 2.9 0 0 0-1.96 3.12c.1.86-.57 1.63-1.45 1.63h-.38c-.86 0-1.6.6-1.76 1.44L14 10", "m22 13-.82-.33c-.86-.34-1.82.2-1.98 1.11c-.11.7-.72 1.22-1.43 1.22H17", "m11 2 .33.82c.34.86-.2 1.82-1.11 1.98C9.52 4.9 9 5.52 9 6.23V7", "M11 13c1.93 1.93 2.83 4.17 2 5-.83.83-3.07-.07-5-2-1.93-1.93-2.83-4.17-2-5 .83-.83 3.07.07 5 2Z")
    val Pause = arrayOf("M15 3h3a1 1 0 0 1 1 1v16a1 1 0 0 1 -1 1h-3a1 1 0 0 1 -1 -1v-16a1 1 0 0 1 1 -1Z", "M6 3h3a1 1 0 0 1 1 1v16a1 1 0 0 1 -1 1h-3a1 1 0 0 1 -1 -1v-16a1 1 0 0 1 1 -1Z")
    val PhoneCall = arrayOf("M13 2a9 9 0 0 1 9 9", "M13 6a5 5 0 0 1 5 5", "M13.832 16.568a1 1 0 0 0 1.213-.303l.355-.465A2 2 0 0 1 17 15h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2A18 18 0 0 1 2 4a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3a2 2 0 0 1-.8 1.6l-.468.351a1 1 0 0 0-.292 1.233 14 14 0 0 0 6.392 6.384")
    val PhoneOff = arrayOf("M10.1 13.9a14 14 0 0 0 3.732 2.668 1 1 0 0 0 1.213-.303l.355-.465A2 2 0 0 1 17 15h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2 18 18 0 0 1-12.728-5.272", "M22 2 2 22", "M4.76 13.582A18 18 0 0 1 2 4a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3a2 2 0 0 1-.8 1.6l-.468.351a1 1 0 0 0-.292 1.233 14 14 0 0 0 .244.473")
    val Phone = arrayOf("M13.832 16.568a1 1 0 0 0 1.213-.303l.355-.465A2 2 0 0 1 17 15h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2A18 18 0 0 1 2 4a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3a2 2 0 0 1-.8 1.6l-.468.351a1 1 0 0 0-.292 1.233 14 14 0 0 0 6.392 6.384")
    val Play = arrayOf("M5 5a2 2 0 0 1 3.008-1.728l11.997 6.998a2 2 0 0 1 .003 3.458l-12 7A2 2 0 0 1 5 19z")
    val Plus = arrayOf("M5 12h14", "M12 5v14")
    val Power = arrayOf("M12 2v10", "M18.4 6.6a9 9 0 1 1-12.77.04")
    val Radio = arrayOf("M16.247 7.761a6 6 0 0 1 0 8.478", "M19.075 4.933a10 10 0 0 1 0 14.134", "M4.925 19.067a10 10 0 0 1 0-14.134", "M7.753 16.239a6 6 0 0 1 0-8.478", "M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0")
    val RefreshCw = arrayOf("M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8", "M21 3v5h-5", "M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16", "M8 16H3v5")
    val RotateCcw = arrayOf("M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8", "M3 3v5h5")
    val ScanFace = arrayOf("M3 7V5a2 2 0 0 1 2-2h2", "M17 3h2a2 2 0 0 1 2 2v2", "M21 17v2a2 2 0 0 1-2 2h-2", "M7 21H5a2 2 0 0 1-2-2v-2", "M8 14s1.5 2 4 2 4-2 4-2", "M9 9h.01", "M15 9h.01")
    val Search = arrayOf("m21 21-4.34-4.34", "M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0")
    val Send = arrayOf("M14.536 21.686a.5.5 0 0 0 .937-.024l6.5-19a.496.496 0 0 0-.635-.635l-19 6.5a.5.5 0 0 0-.024.937l7.93 3.18a2 2 0 0 1 1.112 1.11z", "m21.854 2.147-10.94 10.939")
    val Settings = arrayOf("M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
    val Share2 = arrayOf("M15 5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M3 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M15 19a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M8.59 13.51L15.42 17.49", "M15.41 6.51L8.59 10.49")
    val ShieldAlert = arrayOf("M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z", "M12 8v4", "M12 16h.01")
    val ShieldCheck = arrayOf("M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z", "m9 12 2 2 4-4")
    val Shield = arrayOf("M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z")
    val Siren = arrayOf("M7 18v-6a5 5 0 1 1 10 0v6", "M5 21a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-1a2 2 0 0 0-2-2H7a2 2 0 0 0-2 2z", "M21 12h1", "M18.5 4.5 18 5", "M2 12h1", "M12 2v1", "m4.929 4.929.707.707", "M12 12v6")
    val Smartphone = arrayOf("M7 2h10a2 2 0 0 1 2 2v16a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-16a2 2 0 0 1 2 -2Z", "M12 18h.01")
    val Square = arrayOf("M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2Z")
    val Star = arrayOf("M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.123 2.123 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.123 2.123 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.122 2.122 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.122 2.122 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.122 2.122 0 0 0 1.597-1.16z")
    val Timer = arrayOf("M10 2L14 2", "M12 14L15 11", "M4 14a8 8 0 1 0 16 0a8 8 0 1 0 -16 0")
    val Trash2 = arrayOf("M10 11v6", "M14 11v6", "M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6", "M3 6h18", "M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2")
    val TriangleAlert = arrayOf("m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3", "M12 9v4", "M12 17h.01")
    val Trophy = arrayOf("M10 14.66V17a1 1 0 0 1-1 1 2 2 0 0 0-2 2v2", "M14 14.66V17a1 1 0 0 0 1 1 2 2 0 0 1 2 2v2", "M17.916 10H19.5A2.5 2.5 0 0 0 22 7.5V5a1 1 0 0 0-1-1h-3", "M4 22h16", "M6 9a6 6 0 0 0 12 0V3a1 1 0 0 0-1-1H7a1 1 0 0 0-1 1z", "M6.084 10H4.5A2.5 2.5 0 0 1 2 7.5V5a1 1 0 0 1 1-1h3")
    val Type = arrayOf("M12 4v16", "M4 7V5a1 1 0 0 1 1-1h14a1 1 0 0 1 1 1v2", "M9 20h6")
    val UserPlus = arrayOf("M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2", "M5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0", "M19 8L19 14", "M22 11L16 11")
    val UserRound = arrayOf("M7 8a5 5 0 1 0 10 0a5 5 0 1 0 -10 0", "M20 21a8 8 0 0 0-16 0")
    val UserX = arrayOf("M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2", "M5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0", "M17 8L22 13", "M22 8L17 13")
    val UsersRound = arrayOf("M18 21a8 8 0 0 0-16 0", "M5 8a5 5 0 1 0 10 0a5 5 0 1 0 -10 0", "M22 20c0-3.37-2-6.5-4-8a5 5 0 0 0-.45-8.3")
    val Users = arrayOf("M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2", "M16 3.128a4 4 0 0 1 0 7.744", "M22 21v-2a4 4 0 0 0-3-3.87", "M5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0")
    val Video = arrayOf("m16 13 5.223 3.482a.5.5 0 0 0 .777-.416V7.87a.5.5 0 0 0-.752-.432L16 10.5", "M4 6h10a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-8a2 2 0 0 1 2 -2Z")
    val Volume2 = arrayOf("M11 4.702a.705.705 0 0 0-1.203-.498L6.413 7.587A1.4 1.4 0 0 1 5.416 8H3a1 1 0 0 0-1 1v6a1 1 0 0 0 1 1h2.416a1.4 1.4 0 0 1 .997.413l3.383 3.384A.705.705 0 0 0 11 19.298z", "M16 9a5 5 0 0 1 0 6", "M19.364 18.364a9 9 0 0 0 0-12.728")
    val VolumeX = arrayOf("M11 4.702a.7.7 0 0 0-1.203-.498L6.413 7.587A1.4 1.4 0 0 1 5.416 8H3a1 1 0 0 0-1 1v6a1 1 0 0 0 1 1h2.416a1.4 1.4 0 0 1 .997.413l3.383 3.384A.7.7 0 0 0 11 19.298z", "m16.5 14.5 5-5", "m16.5 9.5 5 5")
    val Watch = arrayOf("M12 10v2.2l1.6 1", "m16.13 7.66-.81-4.05a2 2 0 0 0-2-1.61h-2.68a2 2 0 0 0-2 1.61l-.78 4.05", "m7.88 16.36.8 4a2 2 0 0 0 2 1.61h2.72a2 2 0 0 0 2-1.61l.81-4.05", "M6 12a6 6 0 1 0 12 0a6 6 0 1 0 -12 0")
    val Wind = arrayOf("M12.8 19.6A2 2 0 1 0 14 16H2", "M17.5 8a2.5 2.5 0 1 1 2 4H2", "M9.8 4.4A2 2 0 1 1 11 8H2")
    val X = arrayOf("M18 6 6 18", "m6 6 12 12")
}

/** Builds a Lucide-style stroked icon from SVG path strings; [strokeWidth] defaults to the Lucide 2. */
fun lucide(name: String, vararg paths: String, strokeWidth: Float = 2f): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        paths.forEach { d ->
            addPath(PathParser().parsePathString(d).toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        }
    }.build()
