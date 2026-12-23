set -e
A=/workspace/work/android; J=$(ls -d $A/jdk-17*)/bin; R=$A/robo
CP=$R/stubcls:$(cat $R/cp.txt | tr '\n' ':')$A/outmg/cls:$A/Megh/libs/tdlib.jar:$R/res
mkdir -p $R/cls && $J/javac -nowarn -encoding UTF-8 -cp $CP:$A/plat/android-34/android.jar -d $R/cls $R/src/com/sojib/meghghor/*.java 2>&1 | grep -v warning || true
mkdir -p $R/dep && ln -sf $(grep android-all $R/cp.txt) $R/dep/ 2>/dev/null || true
cd $R && qemu-x86_64 -L /usr/x86_64-linux-gnu $R/jdk64/bin/java -Xmx3g -Drobolectric.offline=true -Drobolectric.dependency.dir=$R/dep $JOPTS -cp $CP:$R/cls org.junit.runner.JUnitCore com.sojib.meghghor.UiTest
