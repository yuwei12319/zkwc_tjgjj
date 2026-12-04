package com.file.importtodb.hive_xh.out;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.sql.Timestamp;
import java.text.ParseException;
import java.util.List;

import org.apache.hadoop.hive.ql.exec.vector.BytesColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.ColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.DoubleColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.ListColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.LongColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.StructColumnVector;
import org.apache.hadoop.hive.serde2.io.HiveDecimalWritable;
import org.apache.hadoop.hive.common.type.HiveDecimal;
import org.apache.hadoop.hive.ql.exec.vector.DecimalColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.MapColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.TimestampColumnVector;
import org.apache.hadoop.hive.ql.exec.vector.VectorizedRowBatch;
import org.apache.log4j.Logger;
import org.apache.orc.TypeDescription;
import org.apache.orc.Writer;

import com.hive_xh.utils.XhHelper;

/**
 * 写ORC格式的文件 目前仅支持 基本类型，map<基本类型，基本类型>，array<基本类型>， map<基本类型,array<基本类型>>
 * 的数据 org.apache.orc.mapred.OrcMapredRecordWriter
 * 
 * @author wm
 * @date 2017-06-13
 */
public class OrcOuter extends HdfsOuter {

	Logger logger = Logger.getLogger(OrcOuter.class);

	private Writer writer;
	private VectorizedRowBatch batch;
	private TypeDescription schema;

	private  String FIELDS_SEPARATOR = "\001";
	
	private  String COLLECTION_SEPARATOR = "\002";
	private  String MAP_KEYS_SEPARATOR = "\003";
	private  String COLLECTION_ITEMS_SEPARATOR = "\004";
	//复杂类型的分隔符的累加器
	private int separatorCounter = 0;

	public OrcOuter(Writer writer, TypeDescription schema,
			VectorizedRowBatch batch) {
		this.writer = writer;
		this.schema = schema;
		this.batch = batch;
	}

	@Override
	public long writer(String line, long row) throws ParseException,
			IOException {
		if (!"".equals(line)) {
			row = batch.size++;
			String[] content = line.split(FIELDS_SEPARATOR);
			for (int index = 0; index < schema.getChildren().size(); index++) {

				TypeDescription type = schema.getChildren().get(index);
				// 处理"" 与\N(null)
				String columnValue = index < content.length ? content[index]: "";
				
				separatorCounter = 0;
				setColumn(type, batch.cols[index], (int) row, columnValue);
			}
		}
		return row;
	}

	/**
	 * 单元格写值
	 * 
	 * @param type
	 * @param columnVector
	 * @param row
	 * @param value
	 * @throws UnsupportedEncodingException
	 * @throws ParseException
	 */
	private void setColumn(TypeDescription type, ColumnVector columnVector,
			int row, String value) throws UnsupportedEncodingException,
			ParseException {
		if ("\\N".equals(value)
				|| ("".equals(value) && !"STRING".equals(type.getCategory()
						.name()))) {
			// 处理null 值
			columnVector.noNulls = false;
			columnVector.isNull[row] = true;
		} else {

			if ("INT".equals(type.getCategory().name())
					|| "LONG".equals(type.getCategory().name())) {
				// BYTE SHORT INT LONG
				((LongColumnVector) columnVector).vector[row] = Long
						.valueOf(value.trim());
			} else if ("DATE".equals(type.getCategory().name())) {

				((LongColumnVector) columnVector).vector[row] = XhHelper
						.getDateDiff(value);
			} else if ("FLOAT".equals(type.getCategory().name())
					|| "DOUBLE".equals(type.getCategory().name())) {

				((DoubleColumnVector) columnVector).vector[row] = Double
						.valueOf(value.trim());
			} else if ("DECIMAL".equals(type.getCategory().name())) {

				((DecimalColumnVector) columnVector).vector[row] = new HiveDecimalWritable(
						HiveDecimal.create(value.trim()));
			} else if ("BOOLEAN".equals(type.getCategory().name())) {

				((LongColumnVector) columnVector).vector[row] = "true"
						.equals(value.trim()) ? 1L : 0L;
			} else if ("TIMESTAMP".equals(type.getCategory().name())) {

				((TimestampColumnVector) columnVector).time[row] = Timestamp
						.valueOf(value.trim()).getTime();
			} else if ("STRING".equals(type.getCategory().name())
					|| "VARCHAR".equals(type.getCategory().name())
					|| "CHAR".equals(type.getCategory().name())
					|| "BINARY".equals(type.getCategory().name())) {

				((BytesColumnVector) columnVector).setVal(row, value
						.getBytes("UTF8"), 0, value.getBytes("UTF8").length);
			} else if ("MAP".equals(type.getCategory().name())) {

				setMapValue(type, (MapColumnVector) columnVector, row, value);
			} else if ("LIST".equals(type.getCategory().name())) {

				setListValue(type, (ListColumnVector) columnVector, row, value);
			} else if ("STRUCT".equals(type.getCategory().name())) {

				setStructValue(type, (StructColumnVector) columnVector, row,
						value);
			} else {
				logger.error(schema + " 系统暂不支持该类型！");
				throw new IllegalArgumentException("Unknown type " + schema);
			}
		}
	}

	/**
	 * MAP 单元格设置值
	 * 
	 * @param schema
	 * @param vector
	 * @param row
	 * @param field
	 * @throws UnsupportedEncodingException
	 * @throws ParseException
	 */
	private void setMapValue(TypeDescription type, MapColumnVector vector,
			int row, String field) throws UnsupportedEncodingException,
			ParseException {
		TypeDescription keyType = type.getChildren().get(0);
		TypeDescription valueType = type.getChildren().get(1);
		// 现场发现当array<map<String,String>> 这种数据类型的时候。key,value分隔符的分隔符为\004
		// 集合分隔符为\003
		// String[] value = field.split("\002");
		String[] value = field.split(getFieldSeparator(separatorCounter++));
		vector.offsets[row] = vector.childCount;
		vector.lengths[row] = value.length;
		vector.childCount += vector.lengths[row];
		vector.keys.ensureSize(vector.childCount, vector.offsets[row] != 0);
		vector.values.ensureSize(vector.childCount, vector.offsets[row] != 0);
		int e = 0;
		for (String entry : value) {
			String[] keyValue = entry
					.split(getFieldSeparator(separatorCounter++));
			setColumn(keyType, vector.keys, (int) vector.offsets[row] + e,
					keyValue[0]);
			setColumn(valueType, vector.values, (int) vector.offsets[row] + e,
					keyValue.length == 1 ? "" : keyValue[1]);
			e += 1;
			separatorCounter--;
		}
		separatorCounter--;
	}

	/**
	 * LIST 类型 设置单元格值
	 * 
	 * @param schema
	 * @param vector
	 * @param row
	 * @param field
	 * @throws UnsupportedEncodingException
	 * @throws ParseException
	 */
	private void setListValue(TypeDescription type, ListColumnVector vector,
			int row, String field) throws UnsupportedEncodingException,
			ParseException {
		String[] value = field.split(getFieldSeparator(separatorCounter++));
		TypeDescription elemType = type.getChildren().get(0);
		vector.offsets[row] = vector.childCount;
		vector.lengths[row] = value.length;
		vector.childCount += vector.lengths[row];
		vector.child.ensureSize(vector.childCount, vector.offsets[row] != 0);
		for (int e = 0; e < vector.lengths[row]; ++e) {
			setColumn(elemType, vector.child, (int) vector.offsets[row] + e,
					value[e]);
		}
		separatorCounter--;
	}

	/**
	 * Struct 类型 设置单元格值
	 * 
	 * @param schema
	 * @param vector
	 * @param row
	 * @param field
	 * @throws UnsupportedEncodingException
	 * @throws ParseException
	 */
	private void setStructValue(TypeDescription type,
			StructColumnVector vector, int row, String field)
			throws UnsupportedEncodingException, ParseException {
		String[] value = field.split(getFieldSeparator(separatorCounter));
		List<TypeDescription> children = type.getChildren();
		for (int c = 0; c < value.length; ++c) {
			setColumn(children.get(c), vector.fields[c], row, value[c]);
		}
	}

	/*
	 * private void setUnionValue(TypeDescription schema, UnionColumnVector
	 * vector, int row, OrcUnion value) { List<TypeDescription> children =
	 * schema.getChildren(); int tag = value.getTag() & 0xff; vector.tags[row] =
	 * tag; setColumn(children.get(tag), vector.fields[tag], row,
	 * value.getObject()); }
	 */

	/**
	 * 获取ORC 复杂类型的分隔符。ORC为树形结构。分隔符默认是递增的 \001,\002,\003,\004
	 * 
	 * @param separatorCounter
	 * @return String
	 */
	private String getFieldSeparator(int separatorCounter) {

		String fieldSeparator = FIELDS_SEPARATOR;
		switch (separatorCounter) {
		case 0:
			fieldSeparator = COLLECTION_SEPARATOR;
			break;
		case 1:
			fieldSeparator = MAP_KEYS_SEPARATOR;
			break;
		case 2:
			fieldSeparator = COLLECTION_ITEMS_SEPARATOR;
			break;
		/*
		 * case 3: fieldSeparator="\005";
		 * System.out.println("-----005----------"); break;
		 */
		default:
			throw new IllegalArgumentException("不支持的数据类型：" + schema);

		}
		return fieldSeparator;
	}

	@Override
	public void close() throws IOException {
		writer.close();
	}

	@Override
	public void flush() throws IOException {
		if (batch.size > 0) {
			writer.addRowBatch(batch);
			batch.reset();
		}

	}
	
	public String getFIELDS_SEPARATOR() {
		return FIELDS_SEPARATOR;
	}

	public void setFIELDS_SEPARATOR(String fIELDS_SEPARATOR) {
		FIELDS_SEPARATOR = fIELDS_SEPARATOR;
	}

}
