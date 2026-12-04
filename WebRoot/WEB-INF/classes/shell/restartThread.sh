#!/bin/bash

tomcat_home=/root/yuw/hdmsweb
#SHUTDOWN=${tomcat_home}/bin/shutdown.sh
StartTomcat=${tomcat_home}/bin/startup.sh
TomcatCache=${tomcat_home}/work
echo "准备杀掉${tomcat_home}"
 
# 获取tomcat进程ID
#TomcatID=$(ps -ef |grep hdm |grep -w 'hdm'|grep -v 'grep'|awk 'NR==1{print $2}')
#TomcatID=$(ps -ef |grep hdm |grep -v 'grep'|awk 'NR==1{print $2}')
TomcatIdList=$(ps -ef |grep hdm |grep -v 'grep'|awk '{print $2}')
#杀掉原tomcat所有进程
for TomcatId in $TomcatIdList
do
     echo "tomcatId is ${TomcatId}"
     kill -9 ${TomcatId}
     echo "已杀掉进程${TomcatId}"
done
#     ps -ef |grep hdm |grep -v 'grep'|awk '{print $2}'|xargs kill -9
#     kill -9 ${TomcatID}
     echo "已杀掉所有TOMCAT服务进程， 5秒后重启---------"   
#sleep 5
     #清理tomcat缓存
     rm -rf ${TomcatCache}
     sh ${StartTomcat}
echo "--------------重启完成--------------------"
