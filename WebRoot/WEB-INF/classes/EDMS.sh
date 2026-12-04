#!/bin/sh
if [ "$1" = "" ]; then
        echo "**********************************************************"
        echo "#Usage: sh EDMS.sh [CREATE_SCAN] [VALUE_TO_BE_SCANTASKNAME]"
        echo "#Usage: sh EDMS.sh [ENCRYPT] [VALUE_TO_BE_ENCRYPT]"
        echo "**********************************************************"
        exit 1
elif [ "$1" = "CREATE_SCAN" ] ; then
        if [ "$2" = "" ] ; then
                echo "**********************************************************"
                echo "#Usage: sh EDMS.sh [CREATE_SCAN] [VALUE_TO_BE_SCANTASKNAME]"
                echo "**********************************************************"
        else
        java -cp .:../lib/* com.zhhr.controller_cli.ShellScanController $2
        fi
elif [ "$1" = "ENCRYPT" ] ; then
        if [ "$2" = "" ] ; then
                echo "**********************************************************"
                echo "#Usage: sh EDMS.sh [ENCRYPT] [VALUE_TO_BE_ENCRYPT]"
                echo "**********************************************************"
        else
        java -cp .:../lib/* com.zhhr.util.EncryptPassword $2
        fi
elif [ "$1" = "EXCUTE_MASKING" ] ; then
        if [ "$2" = "" ] ; then
                echo "格式不正确，正确格式: sh EDMS.sh EXCUTE_MASKING 任务名称"
        else
       		    java -cp .:../lib/*  com.zhhr.controller_cli.ShellTaskController $2 $3
        fi
elif [ "$1" = "EXECUTE_SCAN" ] ; then
        if [ "$2" = "" ] ; then
                echo "格式不正确，正确格式: sh EDMS.sh  EXECUTE_SCAN  扫描任务名称"
        else
       		    java -cp .:../lib/*  com.zhhr.controller_cli.ShellStartScanController $2
        fi
 elif [ "$1" = "CREATE_MASKING" ] ; then
        if [ "$2" = "" ] ; then
                echo "格式不正确，正确格式: sh EDMS.sh CREATE_MASKING  脱敏任务名称"
        else
       		    java -cp .:../lib/*  com.zhhr.controller_cli.ShellCreateAndPreTaskController $2
        fi  
 elif [ "$1" = "PRE_MASKING" ] ; then
        if [ "$2" = "" ] ; then
                echo "格式不正确，正确格式: sh EDMS.sh PRE_MASKING  脱敏任务名称"
        else
       		    java -cp .:../lib/*  com.zhhr.controller_cli.ShellPretreatmentTaskController $2
        fi  
 elif [ "$1" = "CREATE_SOURCE" ] ; then
        if [ "$2" = "" ] ; then
                echo "格式不正确，正确格式: sh EDMS.sh CREATE_SOURCE  源名称"
        else
       		    java -cp .:../lib/*  com.zhhr.controller_cli.ShellSourceAndTargetController SOURCE $2
        fi      
  elif [ "$1" = "CREATE_TARGET" ] ; then
        if [ "$2" = "" ] ; then
                echo "格式不正确，正确格式: sh EDMS.sh CREATE_TARGET  目标名称"
        else
       		    java -cp .:../lib/*  com.zhhr.controller_cli.ShellSourceAndTargetController TARGET $2
        fi                         
fi
result=$(java -cp .:../lib/*  com.zhhr.controller_cli.ShellResultController $1 $2 $3 | tail -1)
echo  $result