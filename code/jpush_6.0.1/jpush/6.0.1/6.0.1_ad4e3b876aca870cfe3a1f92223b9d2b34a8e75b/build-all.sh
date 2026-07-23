#!/usr/bin/env bash
!/bin/bash
# 打包脚本。本地调试所用。
# windows和mac可能存在不兼容问题导致命名无法运行。
# 查看方法。1.vim file 2.:set ff? 3:set ff=unix
# 传入jpush时会打包jpush的相关文件，传入janalysis时会打包janalysis的相关文件。

#全局给sdk中源码的log日志加上判断条件，为了让混淆将不需要的log日志去掉
function trace_dir(){
    if [ ! -n "$1" ] ;then
            echo "you must input a path!"
            exit 1
        else
            echo "the root path you input is $1"
    fi
    rootdir=$1

    for file in `ls $1`
    do
        if [ -d $1"/"$file ]  #//注意此处之间一定要加上空格，否则会报错
        then
            trace_dir $1"/"$file
        else
            filename=$1"/"$file
            echo "$filename"
            if [ "${filename##*.}"x = "java"x ]
            then
                echo "$conditionstr"
                sed  -i "" 's/^[[:space:]]*Logger.d(/if('`echo $conditionstr`')Logger.d(/g' $filename
                sed  -i "" 's/^[[:space:]]*Logger.v/if('`echo $conditionstr`')Logger.v/g' $filename
                sed  -i "" 's/^[[:space:]]*Logger.i(/if('`echo $conditionstr`')Logger.i(/g' $filename
                sed  -i "" 's/^[[:space:]]*Logger.w(/if('`echo $conditionstr`')Logger.w(/g' $filename
                sed  -i "" 's/^[[:space:]]*Logger.e(/if('`echo $conditionstr`')Logger.e(/g' $filename
            fi

        fi
    done
}
function reset_proj_source(){
   if [ ! -n "$1" ] ;then
         echo "not need drop stash"
   else
         git stash
         git stash drop
         git stash pop
   fi
}
function echo_red()
{
    echo -e '\033[0;31;1m'
    echo -e  $1
    echo -e '\033[0m'
}
function checkSuccess()
{
    lastCmdReturnCode=$1
    if [ $lastCmdReturnCode -eq 0 ]
    then
        echo_red "running success, execute other."
    else
        echo_red "running failed, exit all."
        exit 1
    fi
}


function usage()
{
    echo_red "must have one param"
}

rm -rf ./dist
buildname=$1

if [ ! -n "$2" ] ;then
            echo "not need remove debug log"
       else
            git stash
            conditionstr=cn.jpush.android.BuildConfig.INTERNAL_USE
            echo "$conditionstr"
            trace_dir ./pushsdk/src/main/java
       fi
        echo "will build jpush";



./gradlew clean
checkSuccess $?

source ./build.properties

cp -rf ./mavenCentral/ ./dist/mavenCentral/
checkSuccess $?

# 替换发布资源版本信息
mvn_path="./dist/mavenCentral"

if [ -d $mvn_path ]; then
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/jpush/mvn_publish.properties
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/jpush_google/mvn_publish.properties
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/jpush_debug/mvn_publish.properties
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/xiaomi/mvn_publish.properties
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/fcm/mvn_publish.properties
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/huawei/mvn_publish.properties
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/meizu/mvn_publish.properties
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/oppo/mvn_publish.properties
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/vivo/mvn_publish.properties
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/honor/mvn_publish.properties
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/jpush_jscearios_debug/mvn_publish.properties
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/jpush_jscenarios/mvn_publish.properties
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/jpush_google_jscenarios/mvn_publish.properties
  sed -i "" "s/*.*.*/$jpushsdkvname/g" $mvn_path/nio/mvn_publish.properties

fi


./gradlew :push-support:assemble
checkSuccess $?
./gradlew :pushsdk-local:assemble
checkSuccess $?
./gradlew :pushsdk:assemble
checkSuccess $?
./gradlew :third-push-xiaomi:assemble
checkSuccess $?
./gradlew :third-push-meizu:assemble
checkSuccess $?
./gradlew :third-push-fcm:assemble
checkSuccess $?
./gradlew :third-push-oppo:assemble
checkSuccess $?
./gradlew :third-push-huawei:assemble
checkSuccess $?
./gradlew :third-push-vivo:assemble
checkSuccess $?
./gradlew :third-push-honor:assemble
checkSuccess $?
./gradlew :third-push-nio:assemble
checkSuccess $?
./gradlew :jscenarios:assemble
checkSuccess $?
#////////////
./gradlew :jpush-package:assemble
checkSuccess $?
./gradlew :third_basic:assemble
checkSuccess $?
./gradlew :third_push_dy:assemble
checkSuccess $?

cp -rf pushsdk/resources/jpush-android/res/ jpush_dy_package/src/main/res/
checkSuccess $?
./gradlew jpush_dy_package:assemble
checkSuccess $?
rm -rf jpush_dy_package/src/main/res/
checkSuccess $?


rm -rf pushsdk/resources/jpush-android/example
checkSuccess $?
rm -rf pushsdk/resources/jpush-android/libs;
checkSuccess $?
#rm -rf ./dist/*.jar

reset_proj_source $2

checkSuccess $?
if [ $? -eq 0 ]
then
    echo_red "CONGRATULATIONS!!! ALL SUCCESSFUL."
    rm -rf ChangeLog.txt
    rm -rf ZKM.log
else
    echo_red "LAST TASK HAS FAILED. PLEASE TRY AGAIN BY YOURSELF"
    git stash pop
    exit 1
fi

exit
