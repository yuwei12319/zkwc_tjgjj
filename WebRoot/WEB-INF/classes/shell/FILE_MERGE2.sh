#!/bin/bash
#author:zhhr
#date:
#email:
#function:split a big file to a small file.
combine_path=$1
combine_name=$2
target_path=$3
target_name=$4
if [ $# -lt 4 ];then
    echo "parameter eroor!"
    echo "the third patameter is the combine  source path "
    echo "the second patameter is combine source name "
    echo "the third patameter is the combine  target path "
    echo "the fourth patameter is the combine  target name "
else
    if  [ ! -d $target_path  ]; then
       mkdir $target_path
       cd $target_path
      # find $target_path  -name  "${target_name}*" -exec rm -f {} \;
       file=`ls ${combine_path}${combine_name}-_-*`
       for i in $file; do cat $i   >> $target_name  &&  rm -f  ${i} ;done
    else 
       cd $target_path
      # find ${target_path}  -name  "${target_name}*"  -exec rm -f {} \;
       file=`ls ${combine_path}${combine_name}-_-*`
       for i in $file; do cat $i   >> $target_name  &&  rm -f  ${i} ;done
    fi
fi
