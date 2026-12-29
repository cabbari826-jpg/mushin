# Shrink and optimise the libraries (Compose above all), but leave our own code whole and readable:
# Room, serialization, widgets, workers and the Whisper JNI bridge all look things up by name.
-dontobfuscate
-keep class app.mushin.** { *; }
# the stemmer finds its methods by reflection
-keep class org.tartarus.snowball.Among { *; }
-keep class org.tartarus.snowball.SnowballProgram { *; }
-keep class org.tartarus.snowball.ext.russianStemmer { *; }
-keep class org.tartarus.snowball.ext.englishStemmer { *; }
