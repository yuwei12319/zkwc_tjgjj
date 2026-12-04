#!/bin/bash
#author:zhhr
#date:
#email:
#function:split a big file to a small file.
combine_path=$1
#combine_name=$2
target_path=$2
target_name=$3
if [ $# -lt 3 ];then
    echo "parameter eroor!"
    echo "the third patameter is the combine  source path "
   # echo "the second patameter is combine source name "
    echo "the third patameter is the combine  target path "
    echo "the fourth patameter is the combine  target name "
else
    if  [ ! -d $target_path  ]; then
       mkdir $target_path
       cd $target_path
       rm -f  ${target_path}${target_name}
       file=`ls ${combine_path}`
       cd ${combine_path}
       cat $file  >>${target_path}$target_name  

    else 
       cd $target_path
        rm -f ${target_path}${target_name}
       file=`ls ${combine_path}*`
       cd ${combine_path}
       cat $file   >> ${target_path}$target_name  
    fi
fi
