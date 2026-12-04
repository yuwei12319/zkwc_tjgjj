#!/bin/bash
#author:zhhr
#date:
#email:
#function:split a big file to a small file.

source_name=$1
line=$2
table_name=$3
target_path=$4
if [ $# -lt 3  ];then
    echo "parameter eroor!"
    echo "the first parameter is the source file name!"
    echo "the second parameter is your split file line "
    echo "the third patameter is the split file name "
    echo "the fourth patameter is the target path  "
else 
	if [ ! -d $target_path ];then
	    mkdir $target_path
            cd $target_path
           split -l $line $source_name -d -a 4 ${table_name}_
        else
           cd $target_path
           split -l $line $source_name -d -a 4 ${table_name}_

        fi
fi


