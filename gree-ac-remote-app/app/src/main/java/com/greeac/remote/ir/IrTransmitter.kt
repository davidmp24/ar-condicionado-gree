package com.greeac.remote.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import com.greeac.remote.domain.model.IrSignal

sealed interface IrTransmissionResult {
    data object Success : IrTransmissionResult
    data object NoHardwareEmitter : IrTransmissionResult
    data class Failure(val reason: String) : IrTransmissionResult
}

interface IrTransmitter {
    fun hasIrEmitter(): Boolean
    fun transmit(signal: IrSignal): IrTransmissionResult
}

class AndroidIrTransmitter(context: Context) : IrTransmitter {

    private val consumerIrManager: ConsumerIrManager? =
        context.applicationContext.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    override fun hasIrEmitter(): Boolean {
        val manager = consumerIrManager ?: return false
        return try {
            manager.hasIrEmitter()
        } catch (exception: SecurityException) {
            false
        } catch (exception: RuntimeException) {
            false
        }
    }

    override fun transmit(signal: IrSignal): IrTransmissionResult {
        val manager = consumerIrManager ?: return IrTransmissionResult.NoHardwareEmitter
        if (!hasIrEmitter()) {
            return IrTransmissionResult.NoHardwareEmitter
        }

        return try {
            manager.transmit(signal.frequencyHz, signal.patternMicros)
            IrTransmissionResult.Success
        } catch (exception: SecurityException) {
            IrTransmissionResult.Failure("Permissão TRANSMIT_IR negada pelo sistema.")
        } catch (exception: IllegalArgumentException) {
            IrTransmissionResult.Failure("Padrão IR rejeitado pelo driver: ${exception.message ?: "parâmetro inválido"}")
        } catch (exception: RuntimeException) {
            IrTransmissionResult.Failure("Falha no emissor IR: ${exception.message ?: "erro inesperado"}")
        }
    }
}
