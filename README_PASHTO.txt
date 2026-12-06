LAL MIC – Native Android Bluetooth v1.1

دا د اصلي Android اپلیکیشن پروژه ده، PWA/HTML نه ده.

مهم تخنیکي توپیر:
- AudioRecord د Android د MediaRecorder.AudioSource.MIC سرچینه کاروي؛ یعنې د موبایل خپل مایکروفون ټاکي.
- Bluetooth SCO/Call audio نه فعالوي.
- غږ د Android د Media audio output له لارې ځي؛ که Bluetooth غوږۍ د Media audio لپاره وصل وي، غږ به هلته واورېدل شي.
- د NoiseSuppressor او AutomaticGainControl افېکټونه که موبایل یې ملاتړ وکړي فعالېږي.
- اپلیکیشن غږ نه ثبتوي او نه انټرنېټ ته استوي.

د GitHub له لارې APK جوړول (یوازې د GitHub Pages په څېر نه؛ دا د Android project repository دی):
1) ZIP Extract کړئ.
2) د پروژې ټول فایلونه مستقیم د GitHub repository اصلي برخې ته Upload کړئ.
3) Commit changes وکړئ.
4) د repository په Actions برخه کې Build LAL MIC APK workflow پرانیستل کېږي. که اتومات نه وي چلېدلی، Run workflow ووهئ.
5) د workflow بریالي اجرا وروسته د LAL-MIC-Bluetooth-debug-APK artifact ډاونلوډ کړئ.
6) ZIP artifact خلاص کړئ او app-debug.apk موبایل ته واچوئ.
7) APK نصبولو ته اجازه ورکړئ (Install unknown apps) او APK نصب کړئ.
8) لومړی Bluetooth غوږۍ د موبایل Settings کې وصل کړئ او Media audio فعال پرېږدئ.
9) LAL MIC خلاص کړئ، Start Listening ووهئ او Microphone permission ته Allow ورکړئ.

محدودیتونه:
- د APK جوړولو لپاره GitHub Actions انټرنېټ ته اړتیا لري؛ یو ځل APK جوړ شو، اپ Offline کار کوي.
- د غږ ځنډ او صفاوالی د موبایل، Bluetooth codec/غوږیو، د چاپېریال شور او د مایکروفون د موقعیت پورې تړلي دي.
- اپلیکیشن د موبایل د MIC سرچینه ټاکي، خو د ځینو جوړونکو Android سیستمونه د Audio routing چلند بدلولای شي.
- د ډېر لرې غږ د اخیستلو ضمانت نشته؛ موبایل باید د خبرو سرچینې ته مناسب نږدې وي.
