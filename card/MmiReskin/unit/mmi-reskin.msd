# Rows of MMI-Reskin on the "Add-on settings" page (mib-settings, another package): what it shows.
# mmi-reskin.idx beside it says what may be saved. Both must name the same keys and values.
app mmi-reskin
    title    "MMI Reskin"
    version  "0.25"
    store    kv "/mnt/app/mmi-reskin.conf"
    remount  "/mnt/app"

group "MMI Reskin"

choice MMIRESKIN_CAR
    label    "Car model"
    values   auto a6 s6 a6avant s6avant rs6avant a6allroad a7 s7 rs7
    names    "Like this car" "A6" "S6" "A6 Avant" "S6 Avant" "RS 6 Avant" "A6 allroad" "A7" "S7" "RS 7"
    default  auto
    apply    live
    writer   "/mnt/app/mmi-reskin/set.sh"

choice MMIRESKIN_COLOUR
    label    "Car colour"
    values   silver white black grey blue red brown green
    names    "Silver" "White" "Black" "Dark grey" "Blue" "Red" "Brown" "Green"
    default  silver
    apply    live
    writer   "/mnt/app/mmi-reskin/set.sh"

switch MMIRESKIN_SHINE
    label    "Reflections and flares"
    on       1
    off      0
    default  1
    apply    live
    writer   "/mnt/app/mmi-reskin/set.sh"

switch MMIRESKIN_LOOK
    label    "New look of the lists"
    on       1
    off      0
    default  1
    apply    reboot
    writer   "/mnt/app/mmi-reskin/set.sh"

switch MMIRESKIN_MENU
    label    "3D menu"
    on       1
    off      0
    default  1
    apply    reboot
    writer   "/mnt/app/mmi-reskin/set.sh"
