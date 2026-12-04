package com.greenplum.advanced_copy.disruptor;

import com.lmax.disruptor.EventFactory;


public class StringEventFactory implements EventFactory<StringEvent>{

	public StringEvent newInstance() {
		return new StringEvent();
	}

}
