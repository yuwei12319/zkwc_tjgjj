#!/bin/sh
if [ "$1" = "" ]; then
        echo "**********************************************************"
        echo "#Usage: sh CLI10.sh [ADD_SCAN_TASK] [VALUE_TO_BE_SCANTASKNAME]"
        echo "#Usage: sh CLI10.sh [ENCRYPT] [VALUE_TO_BE_ENCRYPT]"
        echo "**********************************************************"
        exit 1
elif [ "$1" = "ADD_SCAN_TASK" ] ; then
        if [ "$2" = "" ] ; then
                echo "**********************************************************"
                echo "#Usage: sh CLI10.sh [ADD_SCAN_TASK] [VALUE_TO_BE_SCANTASKNAME]"
                echo "**********************************************************"
        else
        java -cp .:./lib/* com.zhhr.controller.conf.ScanController $2
        fi
elif [ "$1" = "ENCRYPT" ] ; then
        if [ "$2" = "" ] ; then
                echo "**********************************************************"
                echo "#Usage: sh CLI10.sh [ENCRYPT] [VALUE_TO_BE_ENCRYPT]"
                echo "**********************************************************"
        else
        java -cp .:./lib/* com.zhhr.util.EncryptPassword $2
        fi
elif [ "$1" = "startTask" ] ; then
        if [ "$2" = "" ] ; then
                echo "格式不正确，正确格式: sh masker.sh startTask 任务名称"
        else
       		    java -cp .:/home/hdmweb/webapps/hdm/WEB-INF/lib/*  com.zhhr.controller_cli.ShellTaskController $2
        fi
elif [ "$1" = "startScan" ] ; then
        if [ "$2" = "" ] ; then
                echo "格式不正确，正确格式: sh masker.sh startScan 扫描名称"
        else
       		    java -cp .:/home/hdmweb/webapps/hdm/WEB-INF/lib/*  com.zhhr.controller_cli.ShellStartScanController $2
        fi
fi