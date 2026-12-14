package com.corpaliv.albalab.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import com.corpaliv.albalab.data.local.Perfil
import com.corpaliv.albalab.repository.PerfilRepository
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.maps.shouldContainKey
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModelTest : StringSpec({

    val dispatcher = StandardTestDispatcher()
    beforeTest { Dispatchers.setMain(dispatcher) }
    afterTest { Dispatchers.resetMain() }

    val guardado = Perfil("Ana Pérez", "ana@correo.cl", rutaFoto = "/fotos/vieja.jpg")

    // Repositorio falso: Room se reemplaza por un MutableStateFlow en memoria.
    fun repoCon(inicial: Perfil?): PerfilRepository {
        val tabla = MutableStateFlow(inicial)
        val repo = mockk<PerfilRepository>()
        every { repo.perfil } returns tabla
        coEvery { repo.guardar(any()) } answers { tabla.value = firstArg() }
        coEvery { repo.borrarFoto(any()) } just runs
        return repo
    }

    "carga el perfil guardado en Room" {
        val vm = PerfilViewModel(repoCon(guardado))
        dispatcher.scheduler.runCurrent()

        vm.perfil.value shouldBe guardado
    }

    "guardar con datos válidos actualiza Room y conserva la foto" {
        val repo = repoCon(guardado)
        val vm = PerfilViewModel(repo)
        dispatcher.scheduler.runCurrent()

        vm.guardar("  Ana María ", "ana.maria@correo.cl").shouldBeEmpty()
        dispatcher.scheduler.runCurrent()

        coVerify { repo.guardar(Perfil("Ana María", "ana.maria@correo.cl", "/fotos/vieja.jpg")) }
        vm.mensaje.value shouldBe "Perfil guardado."
    }

    "guardar con datos inválidos devuelve los errores y no toca Room" {
        val repo = repoCon(null)
        val vm = PerfilViewModel(repo)
        dispatcher.scheduler.runCurrent()

        val errores = vm.guardar("", "sin-arroba")
        dispatcher.scheduler.runCurrent()

        errores shouldContainKey "nombre"
        errores shouldContainKey "correo"
        coVerify(exactly = 0) { repo.guardar(any()) }
    }

    "una foto de la cámara se guarda y se borra la anterior" {
        val repo = repoCon(guardado)
        val foto = mockk<Bitmap>()
        coEvery { repo.guardarFoto(foto) } returns "/fotos/nueva.jpg"
        val vm = PerfilViewModel(repo)
        dispatcher.scheduler.runCurrent()

        vm.guardarFotoCamara(foto)
        dispatcher.scheduler.runCurrent()

        vm.perfil.value?.rutaFoto shouldBe "/fotos/nueva.jpg"
        coVerify { repo.borrarFoto("/fotos/vieja.jpg") }
        vm.mensaje.value shouldBe "Foto actualizada."
    }

    "si la imagen de la galería no se puede leer avisa y no cambia la foto" {
        val repo = repoCon(guardado)
        val uri = mockk<Uri>()
        coEvery { repo.guardarFotoDeGaleria(uri) } throws IOException("archivo dañado")
        val vm = PerfilViewModel(repo)
        dispatcher.scheduler.runCurrent()

        vm.guardarFotoGaleria(uri)
        dispatcher.scheduler.runCurrent()

        vm.perfil.value?.rutaFoto shouldBe "/fotos/vieja.jpg"
        vm.mensaje.value shouldBe "No se pudo guardar la foto."
        vm.limpiarMensaje()
        vm.mensaje.value shouldBe null
    }

    "validarPerfil revisa cada campo" {
        validarPerfil("Ana", "ana@correo.cl").shouldBeEmpty()
        validarPerfil("", "")["nombre"] shouldBe "El nombre es obligatorio."
        validarPerfil("", "")["correo"] shouldBe "El correo es obligatorio."
        validarPerfil("Al", "ana@correo.cl")["nombre"] shouldBe "El nombre debe tener al menos 3 caracteres."
        validarPerfil("Ana", "ana@correo")["correo"] shouldBe "El correo no es válido (ejemplo: ana@correo.cl)."
    }
})
