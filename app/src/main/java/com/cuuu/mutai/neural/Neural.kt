package com.cuuu.mutai.neural

import kotlin.math.exp
import kotlin.math.tanh
import kotlin.random.Random

/** Обучающая пример: входы + ожидаемый выход. */
data class Sample(val inputs: FloatArray, val target: FloatArray)

/** Функции активации нейрона и их производные. */
enum class Activation(val label: String, val short: String) {
    SIGMOID("Сигмоида", "σ"),
    RELU("ReLU", "ReLU"),
    LEAKY_RELU("Leaky ReLU", "LReLU"),
    TANH("Tanh", "tanh");

    fun f(x: Float): Float = when (this) {
        SIGMOID -> (1.0 / (1.0 + exp(-x.toDouble()))).toFloat()
        RELU -> if (x > 0f) x else 0f
        LEAKY_RELU -> if (x > 0f) x else 0.01f * x
        TANH -> tanh(x.toDouble()).toFloat()
    }

    /** Производная, выраженная через взвешенную сумму z и уже посчитанный выход a. */
    fun derivative(z: Float, a: Float): Float = when (this) {
        SIGMOID -> a * (1f - a)
        RELU -> if (z > 0f) 1f else 0f
        LEAKY_RELU -> if (z > 0f) 1f else 0.01f
        TANH -> 1f - a * a
    }
}

/** Один нейрон: веса, смещение, взвешенная сумма и активация. */
data class Neuron(val weights: FloatArray, var bias: Float) {
    fun sum(inputs: FloatArray): Float {
        var s = bias
        var i = 0
        while (i < inputs.size && i < weights.size) {
            s += inputs[i] * weights[i]
            i++
        }
        return s
    }

    fun output(inputs: FloatArray, activation: Activation): Float = activation.f(sum(inputs))

    fun deepCopy(): Neuron = Neuron(weights.copyOf(), bias)
}

/** Слой нейронов с общей функцией активации. */
data class Layer(val neurons: List<Neuron>, val activation: Activation) {
    val size: Int get() = neurons.size

    fun deepCopy(): Layer = Layer(neurons.map { it.deepCopy() }, activation)

    companion object {
        fun random(size: Int, inputCount: Int, activation: Activation, random: Random): Layer =
            Layer(
                List(size) {
                    Neuron(
                        FloatArray(inputCount) { (random.nextFloat() * 2f - 1f) * 1.2f },
                        (random.nextFloat() * 2f - 1f) * 0.5f
                    )
                },
                activation
            )
    }
}

/** Результат прямого прохода: активации и sums каждого слоя (нужны для backprop). */
data class ForwardResult(val activations: List<FloatArray>, val sums: List<FloatArray>)

data class TrainReport(
    val epochs: Int,
    val losses: List<Float>,
    val initialLoss: Float,
    val finalLoss: Float,
    val accuracy: Float
)

/** Полносвязная нейросеть с реальным обучением (full-batch SGD + backpropagation). */
class NeuralNetwork(val layers: List<Layer>) {

    val inputSize: Int get() = layers.first().neurons.first().weights.size
    val outputSize: Int get() = layers.last().size

    fun forward(input: FloatArray): ForwardResult {
        val activations = mutableListOf(input.copyOf())
        val sums = ArrayList<FloatArray>(layers.size)
        var current = input
        for (layer in layers) {
            val z = FloatArray(layer.size) { layer.neurons[it].sum(current) }
            val a = FloatArray(layer.size) { layer.activation.f(z[it]) }
            sums.add(z)
            activations.add(a)
            current = a
        }
        return ForwardResult(activations, sums)
    }

    fun predict(input: FloatArray): FloatArray = forward(input).activations.last()

    fun deepCopy(): NeuralNetwork = NeuralNetwork(layers.map { it.deepCopy() })

    fun randomize(seed: Long = System.currentTimeMillis()) {
        val random = Random(seed)
        layers.forEach { layer ->
            layer.neurons.forEach { neuron ->
                for (i in neuron.weights.indices) {
                    neuron.weights[i] = (random.nextFloat() * 2f - 1f) * 1.2f
                }
                neuron.bias = (random.nextFloat() * 2f - 1f) * 0.5f
            }
        }
    }

    fun mse(data: List<Sample>): Float {
        if (data.isEmpty()) return 0f
        var total = 0f
        for (sample in data) {
            val out = predict(sample.inputs)
            for (i in out.indices) {
                val d = out[i] - sample.target.getOrElse(i) { 0f }
                total += d * d
            }
        }
        return total / (data.size * outputSize).toFloat()
    }

    fun accuracy(data: List<Sample>, threshold: Float = 0.5f): Float {
        if (data.isEmpty()) return 0f
        var correct = 0
        for (sample in data) {
            val out = predict(sample.inputs)
            var ok = true
            for (i in out.indices) {
                val expected = sample.target.getOrElse(i) { 0f } >= 0.5f
                if ((out[i] >= threshold) != expected) {
                    ok = false
                    break
                }
            }
            if (ok) correct++
        }
        return correct.toFloat() / data.size.toFloat()
    }

    fun train(
        data: List<Sample>,
        epochs: Int,
        learningRate: Float,
        onEpoch: (Int, Float) -> Unit = { _, _ -> }
    ): TrainReport {
        require(data.isNotEmpty()) { "Нет данных для обучения" }
        val initialLoss = mse(data)
        val losses = ArrayList<Float>(epochs.coerceAtLeast(0))
        val gradW = layers.map { layer -> Array(layer.size) { FloatArray(layer.neurons[it].weights.size) } }
        val gradB = layers.map { FloatArray(it.size) }

        repeat(epochs.coerceAtLeast(0)) { epoch ->
            for (matrix in gradW) for (row in matrix) row.fill(0f)
            for (row in gradB) row.fill(0f)

            // Накопление градиентов по всем примерам (пакетный градиентный спуск).
            for (sample in data) {
                val forwardResult = forward(sample.inputs)
                val deltas = arrayOfNulls<FloatArray>(layers.size)

                for (l in layers.indices.reversed()) {
                    val layer = layers[l]
                    val a = forwardResult.activations[l + 1]
                    val z = forwardResult.sums[l]
                    val delta = FloatArray(layer.size)

                    if (l == layers.lastIndex) {
                        for (j in 0 until layer.size) {
                            val target = sample.target.getOrElse(j) { 0f }
                            delta[j] = (a[j] - target) * layer.activation.derivative(z[j], a[j])
                        }
                    } else {
                        val nextLayer = layers[l + 1]
                        val nextDelta = deltas[l + 1]!!
                        for (j in 0 until layer.size) {
                            var error = 0f
                            for (k in 0 until nextLayer.size) {
                                error += nextLayer.neurons[k].weights[j] * nextDelta[k]
                            }
                            delta[j] = error * layer.activation.derivative(z[j], a[j])
                        }
                    }
                    deltas[l] = delta
                }

                for (l in layers.indices) {
                    val previousActivation = forwardResult.activations[l]
                    val delta = deltas[l]!!
                    for (j in 0 until layers[l].size) {
                        gradB[l][j] += delta[j]
                        val weights = layers[l].neurons[j].weights
                        for (i in previousActivation.indices) {
                            gradW[l][j][i] += delta[j] * previousActivation[i]
                        }
                    }
                }
            }

            // Шаг градиентного спуска.
            val count = data.size.toFloat()
            for (l in layers.indices) {
                for (j in 0 until layers[l].size) {
                    val neuron = layers[l].neurons[j]
                    neuron.bias -= learningRate * gradB[l][j] / count
                    for (i in neuron.weights.indices) {
                        neuron.weights[i] -= learningRate * gradW[l][j][i] / count
                    }
                }
            }

            val loss = mse(data)
            losses.add(loss)
            onEpoch(epoch + 1, loss)
        }

        return TrainReport(
            epochs = epochs,
            losses = losses,
            initialLoss = initialLoss,
            finalLoss = losses.lastOrNull() ?: initialLoss,
            accuracy = accuracy(data)
        )
    }

    companion object {
        fun mlp(
            input: Int,
            hidden: IntArray,
            output: Int,
            hiddenActivation: Activation = Activation.SIGMOID,
            outputActivation: Activation = Activation.SIGMOID,
            random: Random = Random.Default
        ): NeuralNetwork {
            val layers = mutableListOf<Layer>()
            var inputs = input
            for (size in hidden) {
                layers.add(Layer.random(size, inputs, hiddenActivation, random))
                inputs = size
            }
            layers.add(Layer.random(output, inputs, outputActivation, random))
            return NeuralNetwork(layers)
        }
    }
}
