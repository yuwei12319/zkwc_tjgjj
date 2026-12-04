	//对输入字符串进行编码
	function _base64_encode(input) {
		var output = "",chr1, chr2, chr3, enc1, enc2, enc3, enc4,i = 0;
		input = _utf8_encode(input);
		while (i < input.length) {
			chr1 = input.charCodeAt(i++);
			chr2 = input.charCodeAt(i++);
			chr3 = input.charCodeAt(i++);
			enc1 = chr1 >> 2;
			enc2 = ((chr1 & 3) << 4) | (chr2 >> 4);
			enc3 = ((chr2 & 15) << 2) | (chr3 >> 6);
			enc4 = chr3 & 63;
			if (isNaN(chr2)) {
				enc3 = enc4 = 64;
			} else if (isNaN(chr3)) {
				enc4 = 64;
			}
			output = output + data._keyStr.charAt(enc1) + data._keyStr.charAt(enc2)
					+ data._keyStr.charAt(enc3) + data._keyStr.charAt(enc4);
		}
		return output;
	}
	//decode the input msg,added by wangyq
	function _base64_decode(input) {
		input=input||"";
		var output = "",chr1, chr2, chr3,enc1, enc2, enc3, enc4,i = 0;
		input = input.replace(/[^A-Za-z0-9\+\/\=]/g, "");
		while (i < input.length) {
			enc1 = data._keyStr.indexOf(input.charAt(i++));
			enc2 = data._keyStr.indexOf(input.charAt(i++));
			enc3 = data._keyStr.indexOf(input.charAt(i++));
			enc4 = data._keyStr.indexOf(input.charAt(i++));
			chr1 = (enc1 << 2) | (enc2 >> 4);
			chr2 = ((enc2 & 15) << 4) | (enc3 >> 2);
			chr3 = ((enc3 & 3) << 6) | enc4;
			output = output + String.fromCharCode(chr1);
			if (enc3 != 64) {
				output = output + String.fromCharCode(chr2);
			}
			if (enc4 != 64) {
				output = output + String.fromCharCode(chr3);
			}
		}
		output = _utf8_decode(output);
		return output;
	}
		
	function _utf8_encode(string) {
		string = string.replace(/\r\n/g, "\n");
		var utftext = "";
		for ( var n = 0; n < string.length; n++) {
			var c = string.charCodeAt(n);
			if (c < 128) {
				utftext += String.fromCharCode(c);
			} else if ((c > 127) && (c < 2048)) {
				utftext += String.fromCharCode((c >> 6) | 192);
				utftext += String.fromCharCode((c & 63) | 128);
			} else {
				utftext += String.fromCharCode((c >> 12) | 224);
				utftext += String.fromCharCode(((c >> 6) & 63) | 128);
				utftext += String.fromCharCode((c & 63) | 128);
			}

		}
		return utftext;
	}

	function _utf8_decode(utftext) {
		var string = "";
		var i = 0;
		var c = c1 = c2 = 0;
		while (i < utftext.length) {
			c = utftext.charCodeAt(i);
			if (c < 128) {
				string += String.fromCharCode(c);
				i++;
			} else if ((c > 191) && (c < 224)) {
				c2 = utftext.charCodeAt(i + 1);
				string += String.fromCharCode(((c & 31) << 6) | (c2 & 63));
				i += 2;
			} else {
				c2 = utftext.charCodeAt(i + 1);
				c3 = utftext.charCodeAt(i + 2);
				string += String.fromCharCode(((c & 15) << 12) | ((c2 & 63) << 6)
						| (c3 & 63));
				i += 3;
			}
		}
		return string;
	}
		
	//秒转时间
	function timeformation(row){
		if(row==null){
			return ''
		}
		var begintime_ms =Date.parse(new Date(row.startTime.replace(/-/g, "/")));
		var endtime_ms = Date.parse(new Date(row.endTime.replace(/-/g, "/"))); 
		var theTime = parseInt(endtime_ms-begintime_ms)/1000;// 秒
		var theTime1 = 0;// 分
		var theTime2 = 0;// 小时
			if(theTime > 60) {
				theTime1 = parseInt(theTime/60);
				theTime = parseInt(theTime%60);
				if(theTime1 > 60) {
	            	theTime2 = parseInt(theTime1/60);
	            	theTime1 = parseInt(theTime1%60);
	            }
			}
	    var result = ""+parseInt(theTime)+"秒";
	    if(theTime1 > 0) {
	    	result = ""+parseInt(theTime1)+"分"+result;
	    }
	    if(theTime2 > 0) {
	    	result = ""+parseInt(theTime2)+"小时"+result;
	    }
		return result;
	}