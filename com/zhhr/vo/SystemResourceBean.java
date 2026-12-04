/**
 * 
 */
package com.zhhr.vo;

/**
 *  系统资源使用率 CPU、内存、磁盘IO、硬盘使用率
 */
public class SystemResourceBean {

	private int CPUUsed;
	private int memoryUsed;
	private int IOUsed;
	private int diskUsed;
	public int getCPUUsed() {
		return CPUUsed;
	}
	public void setCPUUsed(int cPUUsed) {
		CPUUsed = cPUUsed;
	}
	public int getMemoryUsed() {
		return memoryUsed;
	}
	public void setMemoryUsed(int memoryUsed) {
		this.memoryUsed = memoryUsed;
	}
	public int getIOUsed() {
		return IOUsed;
	}
	public void setIOUsed(int iOUsed) {
		IOUsed = iOUsed;
	}
	public int getDiskUsed() {
		return diskUsed;
	}
	public void setDiskUsed(int diskUsed) {
		this.diskUsed = diskUsed;
	}
	
}
