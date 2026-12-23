set -e
# Needs: JDK 17, Android build-tools (aapt2, zipalign, d8, apksigner), android-34 platform.
# Set ANDROID_TOOLS to a folder holding jdk-17*/, armtools/build-tools/, plat/android-34/, bt/<ver>/.
# Signing: KEYSTORE=/path/release.jks KS_PASS=yourpassword ./build.sh
A=${ANDROID_TOOLS:-$HOME/android-tools}
M=$(cd "$(dirname "$0")" && pwd)
export JAVA_HOME=$(ls -d $A/jdk-17*); export PATH=$JAVA_HOME/bin:$PATH
AAPT2=$A/armtools/build-tools/aapt2; ZA=$A/armtools/build-tools/zipalign
JAR=$A/plat/android-34/android.jar; BT=$(ls -d $A/bt/*)
P=$M/src/main; O=$M/out; TD=$M/libs/tdlib.jar
rm -rf $O; mkdir -p $O/res $O/gen $O/cls $O/dex
$AAPT2 compile --dir $P/res -o $O/res.zip
$AAPT2 link -I $JAR -A $P/assets --manifest $P/AndroidManifest.xml -o $O/base.apk $O/res.zip --java $O/gen --min-sdk-version 26 --target-sdk-version 34
javac -source 8 -target 8 -Xlint:-options -encoding UTF-8 -cp $JAR:$TD -d $O/cls $(find $P/java $O/gen -name '*.java')
java -Xmx2g -cp $BT/lib/d8.jar com.android.tools.r8.D8 --release --min-api 26 --lib $JAR --output $O/dex $(find $O/cls -name '*.class') $TD
cd $O && cp base.apk unsigned.apk && (cd dex && zip -q ../unsigned.apk classes*.dex)
mkdir -p lib && cp -r $M/jni/* lib/ && zip -q -r unsigned.apk lib
$ZA -f -p 4 unsigned.apk aligned.apk
java -jar $BT/lib/apksigner.jar sign --ks ${KEYSTORE:-$M/release.jks} --ks-pass env:KS_PASS --key-pass env:KS_PASS --out Meghghor.apk aligned.apk
java -jar $BT/lib/apksigner.jar verify Meghghor.apk && ls -la Meghghor.apk
